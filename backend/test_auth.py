import concurrent.futures
import tempfile
import unittest
from pathlib import Path
from auth import AuthStore, AuthError


class AuthenticationTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.path = Path(self.tmp.name) / "accounts.db"
        self.now = 1000.0
        self.auth = AuthStore(self.path, clock=lambda: self.now)
        self.payload = {"username": "alice_1", "nickname": "小衣", "password": "a-long-password"}

    def tearDown(self):
        self.tmp.cleanup()

    def register(self, **changes):
        return self.auth.dispatch("/v1/auth/register", dict(self.payload, **changes))

    def error(self, code, path, data, **kwargs):
        with self.assertRaises(AuthError) as caught:
            self.auth.dispatch(path, data, **kwargs)
        self.assertEqual(caught.exception.code, code)
        return caught.exception

    def test_registration_login_and_unique_account(self):
        registered = self.register()
        login = self.auth.dispatch("/v1/auth/login", dict(self.payload, username="ALICE_1"))
        self.assertEqual(registered["user"], login["user"])
        self.assertNotEqual(registered["token"], login["token"])
        self.error("account_exists", "/v1/auth/register", self.payload)
        self.error("account_not_found", "/v1/auth/login", dict(self.payload, username="nobody"))
        self.assertNotIn(b"a-long-password", self.path.read_bytes())
        self.assertNotIn(registered["token"].encode(), self.path.read_bytes())

    def test_persistent_lock_cannot_be_bypassed_by_restart_or_correct_password(self):
        self.register()
        wrong = dict(self.payload, password="wrong-password")
        for count in range(1, 5):
            error = self.error("wrong_password", "/v1/auth/login", wrong)
            self.assertEqual(error.details["attempts_remaining"], 5-count)
        self.assertEqual(self.error("account_locked", "/v1/auth/login", wrong).details["retry_after"], 60)
        self.auth = AuthStore(self.path, clock=lambda: self.now)
        self.error("account_locked", "/v1/auth/login", self.payload)
        self.now += 61
        self.auth.dispatch("/v1/auth/login", self.payload)
        self.assertEqual(self.error("wrong_password", "/v1/auth/login", wrong).details["attempts_remaining"], 4)

    def test_logout_expiry_and_account_identity_isolation(self):
        alice = self.register()
        bob = self.register(username="bob", nickname="小妆")
        self.assertNotEqual(alice["user"]["id"], bob["user"]["id"])
        me = lambda token: self.auth.dispatch("/v1/auth/me", {}, "Bearer " + token)
        self.assertEqual(me(alice["token"])["user"], alice["user"])
        self.auth.dispatch("/v1/auth/logout", {}, "Bearer " + alice["token"])
        self.error("session_expired", "/v1/auth/me", {}, authorization="Bearer " + alice["token"])
        self.assertEqual(me(bob["token"])["user"], bob["user"])
        self.now += 31*86400
        self.error("session_expired", "/v1/auth/me", {}, authorization="Bearer " + bob["token"])

    def test_concurrent_registration_has_one_winner(self):
        def attempt(_):
            try:
                self.register()
                return "created"
            except AuthError as e:
                return e.code
        with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
            results = list(pool.map(attempt, range(3)))
        self.assertEqual(results.count("created"), 1)
        self.assertEqual(results.count("account_exists"), 2)

    def test_validation_and_peer_limit(self):
        self.error("invalid_username", "/v1/auth/register", dict(self.payload, username="../bob"))
        self.error("invalid_password", "/v1/auth/register", dict(self.payload, password="123"))
        self.error("invalid_nickname", "/v1/auth/register", dict(self.payload, nickname=""))
        for _ in range(30):
            self.auth.limit_peer("abuse-test")
        with self.assertRaises(AuthError) as caught:
            self.auth.limit_peer("abuse-test")
        self.assertEqual(caught.exception.code, "rate_limited")
        self.now += 61
        self.auth.limit_peer("abuse-test")


if __name__ == "__main__":
    unittest.main()

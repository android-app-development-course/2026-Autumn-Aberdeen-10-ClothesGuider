"""Browser cookie lifecycle, protected routes, origin checks and static allowlist."""
import http.cookiejar
import json
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path
from http.server import ThreadingHTTPServer
from auth import AuthStore
from server import Api, make_handler


class WebAuthTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.server = ThreadingHTTPServer(('127.0.0.1',0), make_handler(Api(), AuthStore(Path(self.directory.name)/'accounts.db')))
        self.thread = threading.Thread(target=self.server.serve_forever,daemon=True)
        self.thread.start()
        self.base = 'http://127.0.0.1:%s' % self.server.server_port
        self.jar = http.cookiejar.CookieJar()
        self.client = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))

    def tearDown(self):
        self.server.shutdown(); self.server.server_close(); self.thread.join()
        self.directory.cleanup()

    def post(self, action, data=None, origin=None):
        req = urllib.request.Request(self.base+'/web/auth/'+action,
            data=json.dumps(data or {}).encode(), headers={'Content-Type':'application/json','Origin':origin or self.base})
        return self.client.open(req,timeout=10)

    def test_cookie_protected_app_and_revocation(self):
        with self.client.open(self.base+'/app') as response:
            self.assertEqual(response.url,self.base+'/')
            self.assertIn(b'auth-form',response.read())
        with self.post('register',{'username':'web_user','password':'test-password','nickname':'衣衣'}) as response:
            self.assertIn('HttpOnly',response.headers['Set-Cookie'])
            self.assertIn('SameSite=Strict',response.headers['Set-Cookie'])
            self.assertNotIn('token',json.load(response))
        with self.client.open(self.base+'/app') as response:
            self.assertIn(b'app-account.js',response.read())
            self.assertEqual(response.headers['Cache-Control'],'no-store')
        with self.post('me') as response: self.assertEqual(json.load(response)['user']['username'],'web_user')
        old_cookie = list(self.jar)[0].value
        with self.post('logout') as response: self.assertIn('Max-Age=0',response.headers['Set-Cookie'])
        self.assertEqual(len(self.jar),0)
        request = urllib.request.Request(self.base+'/web/auth/me',data=b'{}',headers={'Origin':self.base,'Cookie':'aggrebeauty_session='+old_cookie})
        with self.assertRaises(urllib.error.HTTPError) as error: self.client.open(request)
        self.assertEqual(error.exception.code,401); error.exception.close()

    def test_wrong_origin_and_static_allowlist(self):
        with self.assertRaises(urllib.error.HTTPError) as error: self.post('me',origin='https://another.example')
        self.assertEqual(error.exception.code,403); error.exception.close()
        for path in ['/backend/auth.py','/AGENTS.md','/web/../backend/auth.py','/web/%2e%2e/backend/auth.py']:
            with self.assertRaises(urllib.error.HTTPError) as error: self.client.open(self.base+path)
            self.assertEqual(error.exception.code,404); error.exception.close()
        for path in ['/web/auth.js','/web/app-account.js','/web/auth.css','/web/assets/brand-logo.png','/web/assets/room.jpg']:
            with self.client.open(self.base+path) as response: self.assertEqual(response.status,200)

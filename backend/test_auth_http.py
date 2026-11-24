import json
import tempfile
import threading
import unittest
import urllib.request
import urllib.error
from http.server import ThreadingHTTPServer
from pathlib import Path
from auth import AuthStore
from server import Api, make_handler


class AuthHttpTest(unittest.TestCase):
    def test_real_register_restore_and_revoke_requests(self):
        with tempfile.TemporaryDirectory() as directory:
            auth=AuthStore(Path(directory)/"test.db")
            server=ThreadingHTTPServer(("127.0.0.1",0),make_handler(Api(),auth))
            thread=threading.Thread(target=server.serve_forever,daemon=True);thread.start()
            def post(path,body,token=None):
                req=urllib.request.Request("http://127.0.0.1:%s"%server.server_port+path,
                    data=json.dumps(body).encode(),headers={"Content-Type":"application/json",**({"Authorization":"Bearer "+token} if token else {})})
                with urllib.request.urlopen(req,timeout=10) as response:return json.load(response)
            try:
                account=post("/v1/auth/register",{"username":"http_user","nickname":"小衣","password":"http-password"})
                token=account["token"]
                self.assertEqual(post("/v1/auth/me",{},token)["user"],account["user"])
                self.assertTrue(post("/v1/auth/logout",{},token)["ok"])
                with self.assertRaises(urllib.error.HTTPError) as error:post("/v1/auth/me",{},token)
                self.assertEqual(error.exception.code,401)
                error.exception.close()
            finally:
                server.shutdown();server.server_close();thread.join()

"""Start the local website, then open its login screen in the default browser."""
import json
import os
import sys
import threading
import webbrowser
from urllib.request import urlopen
from pathlib import Path
from http.server import ThreadingHTTPServer

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "backend"))
from server import Api, make_handler


if __name__ == "__main__":
    port = int(os.getenv("PORT", "8877"))
    url = "http://127.0.0.1:%s/" % port
    try:
        server = ThreadingHTTPServer(("127.0.0.1", port), make_handler(Api()))
    except OSError:
        try:
            with urlopen(url + "health", timeout=2) as response:
                if json.load(response).get("service") == "aggrebeauty":
                    print("AggreBeauty website: " + url, flush=True)
                    webbrowser.open(url)
                    sys.exit(0)
        except (OSError, ValueError):
            pass
        print("Port %s is busy. Close the older server or set PORT to another port." % port)
        sys.exit(1)
    print("AggreBeauty website: " + url, flush=True)
    print("Keep this window open. Press Ctrl+C to stop.", flush=True)
    threading.Timer(0.5, lambda: webbrowser.open(url)).start()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()

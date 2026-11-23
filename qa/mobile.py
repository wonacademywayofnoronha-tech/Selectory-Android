"""Launch the APK on Android and exercise the live site's mobile navigation."""
import json
import subprocess
import time
from urllib.request import urlopen

import websocket

def adb(*args):
    return subprocess.check_output(["adb", *args], text=True).strip()

def wait_for(check, seconds=90):
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        try:
            value = check()
            if value:
                return value
        except (OSError, ValueError, IndexError, websocket.WebSocketTimeoutException):
            pass
        time.sleep(1)
    raise RuntimeError("Timed out waiting for " + check.__name__)

package = "app.selectory.mobile.preview"
adb("install", "-r", "app/build/outputs/apk/debug/app-debug.apk")
adb("shell", "am", "start", "-W", "-n", package + "/app.selectory.mobile.MainActivity")
pid = adb("shell", "pidof", package)
adb("forward", "tcp:9222", "localabstract:webview_devtools_remote_" + pid)

def page_socket():
    with urlopen("http://localhost:9222/json/list", timeout=4) as response:
        return json.load(response)[0]["webSocketDebuggerUrl"]

ws = websocket.create_connection(wait_for(page_socket), suppress_origin=True, timeout=60)
sequence = 0
def js(expression):
    global sequence
    sequence += 1
    ws.send(json.dumps({"id":sequence, "method":"Runtime.evaluate",
                        "params":{"expression":expression, "returnByValue":True}}))
    while True:
        reply = json.loads(ws.recv())
        if reply.get("id") == sequence:
            return reply["result"]["result"].get("value")

def home_ready():
    return js("location.hostname==='selectory.vercel.app' && !!document.querySelector('main h1')")

wait_for(home_ready)
metrics = js("({width:innerWidth, content:document.documentElement.scrollWidth, mobile:navigator.userAgent.includes('Mobile')})")
print("Android homepage metrics", metrics, flush=True)
assert metrics["mobile"] and metrics["width"] < 650
assert metrics["content"] <= metrics["width"] + 2
assert js("""!!document.querySelector("main a[href='/tools']")""")
point = js("""(() => {
    const link = [...document.querySelectorAll("main a[href='/tools']")].find(a => a.offsetWidth);
    link.scrollIntoView({block:'center', behavior:'instant'});
    const r = link.getBoundingClientRect();
    return {x:r.x+r.width/2,y:r.y+r.height/2};
})()""")
for kind, points in [('touchStart', [point]), ('touchEnd', [])]:
    sequence += 1
    ws.send(json.dumps({'id':sequence,'method':'Input.dispatchTouchEvent',
                        'params':{'type':kind,'touchPoints':points}}))
    while json.loads(ws.recv()).get('id') != sequence:
        pass
wait_for(lambda: js("location.pathname==='/tools' && !!document.querySelector('main h1')"))
adb("shell","input","keyevent","4")
wait_for(lambda: js("location.pathname==='/' && !!document.querySelector('main h1')"))
print("PASS: launch, mobile width, Tools link, Android Back", flush=True)

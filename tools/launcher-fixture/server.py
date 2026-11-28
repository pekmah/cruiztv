"""Run locally, then adb reverse tcp:45873 tcp:55910 and open http://127.0.0.1:45873/."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from uuid import uuid4
from urllib.parse import urlsplit, parse_qs


class Fixture(BaseHTTPRequestHandler):
    def do_GET(self):
        request = urlsplit(self.path)
        if request.path == "/state":
            state = parse_qs(request.query)
            print("State", state.get("id"), state.get("event"), state.get("length"), flush=True)
            self.send_response(204)
            self.end_headers()
            return
        if request.path != "/":
            self.send_error(404)
            return
        marker = str(uuid4())
        page = f"""<!doctype html><html lang="en"><meta name="viewport" content="width=device-width">
<title>Session check</title>
<style>body {{ background: #141626; color: white; font: 24px sans-serif; padding: 4vw }}
input {{ display: block; font: inherit; width: 80%; margin-top: 12px }}</style>
<h1>Session check</h1><p id="marker">{marker}</p>
<label>Session text<input id="entry" autofocus autocomplete="off"></label>
<script>
const field = document.getElementById('entry');
function report(event) {{
  fetch('/state?id={marker}&event=' + event + '&length=' + field.value.length);
}}
field.addEventListener('input', () => report('edit'));
document.addEventListener('visibilitychange', () => report(document.visibilityState));
report('loaded');
</script></html>""".encode()
        self.send_response(200)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(page)))
        self.end_headers()
        self.wfile.write(page)
        print(f"GET {marker} destination={self.headers.get('Sec-Fetch-Dest', 'unspecified')}", flush=True)


if __name__ == "__main__":
    ThreadingHTTPServer(("127.0.0.1", 55910), Fixture).serve_forever()

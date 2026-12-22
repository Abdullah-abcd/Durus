import sys
from playwright.sync_api import sync_playwright
with sync_playwright() as p:
    b=p.chromium.launch(executable_path="/usr/bin/google-chrome",args=["--allow-file-access-from-files"]);g=b.new_page(viewport={"width":int(sys.argv[3]),"height":int(sys.argv[4])});g.goto("file:///home/claude/design/"+sys.argv[1]);g.wait_for_timeout(500);g.screenshot(path=sys.argv[2])

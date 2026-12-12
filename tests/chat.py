"""Run with Python Playwright and Chromium. Simulates the HTTP endpoints only."""
from pathlib import Path
from shutil import which
from playwright.sync_api import sync_playwright

html = (Path(__file__).resolve().parents[1] / "firmware/src/page.h").read_text()
html = html.split('R"HTML(')[1].split(')HTML"')[0]
history = {"AB12": [], "CD34": []}


def connect(browser, node, width):
    page = browser.new_page(viewport={"width": width, "height": 750})
    page.set_default_timeout(6000)
    page.on("dialog", lambda dialog: dialog.accept(
        "CD34" if "Other" in dialog.message else
        "Team" if "group" in dialog.message else "Ada"))

    def serve(route):
        request = route.request
        if request.url.endswith("/history"):
            route.fulfill(body="\n".join([node]+history[node]))
        elif "/send?" in request.url:
            assert request.url.endswith("node="+node)
            frame = f"A1|{node}|{len(history[node]):08X}|{request.post_data}"
            for dest, records in history.items():
                if dest == node or not request.post_data.startswith("~|"):
                    records.append(frame)
            route.fulfill(body=frame)
        else:
            route.fulfill(content_type="text/html", body=html)

    page.route("**/*", serve)
    page.goto("http://192.168.4.1/")
    page.locator("nav button").first.wait_for()
    return page


with sync_playwright() as p:
    browser = p.chromium.launch(executable_path=which("chromium"))
    phone = connect(browser, "AB12", 375)
    desktop = connect(browser, "CD34", 1100)
    for selector, label in [("nav button:first-child", "Mesh"),
                            ("#direct", "Node AB12"), ("#group", "#Team"),
                            ("nav button:nth-child(2)", "Local")]:
        phone.locator(selector).click()
        body = "İyi | <b>"+label
        phone.fill("input", body)
        phone.click("form button")
        phone.locator("article p", has_text=body).wait_for()
        assert phone.evaluate("document.body.scrollWidth<=innerWidth")
        phone.click("#back")
        if label != "Local":
            desktop.locator("nav button", has_text=label).first.click()
            desktop.locator("article p", has_text=body).wait_for()
    assert len(history["CD34"]) == 3
    history["AB12"].clear()
    phone.reload()
    phone.locator("nav button:nth-child(2)").click()
    phone.locator("article p", has_text="Local").wait_for()
    browser.close()

import threading
import unittest
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from playwright.sync_api import (
    Browser,
    BrowserContext,
    Page,
    Playwright,
    expect,
    sync_playwright,
)

BUILD = Path(__file__).resolve().parents[1] / "build"


class BrowserTest(unittest.TestCase):
    server: ThreadingHTTPServer
    thread: threading.Thread
    playwright: Playwright
    browser: Browser
    context: BrowserContext
    page: Page

    @classmethod
    def setUpClass(cls) -> None:
        if not (BUILD / "site/index.html").is_file():
            raise RuntimeError("Build the site before running browser tests.")
        # Serve from a subdirectory to match a GitHub project Pages URL.
        cls.server = ThreadingHTTPServer(
            ("127.0.0.1", 0), partial(SimpleHTTPRequestHandler, directory=BUILD)
        )
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()
        cls.addClassCleanup(cls.server.server_close)
        cls.addClassCleanup(cls.thread.join, 5)
        cls.addClassCleanup(cls.server.shutdown)
        cls.playwright = sync_playwright().start()
        cls.addClassCleanup(cls.playwright.stop)
        cls.browser = cls.playwright.chromium.launch()
        cls.addClassCleanup(cls.browser.close)

    def setUp(self) -> None:
        self.context = self.browser.new_context()
        self.addCleanup(self.context.close)
        self.page = self.context.new_page()
        self.base_url = f"http://127.0.0.1:{self.server.server_port}/site/"

    def test_build_edit_pivot_and_undo_in_browser(self) -> None:
        self.page.goto(self.base_url)
        mode = self.page.get_by_label("Mode")
        status = self.page.get_by_role("status")
        expect(mode).to_be_enabled(timeout=45_000)
        rows = self.page.locator("#arc-values tr")
        expect(rows).to_have_count(13)
        expect(self.page.locator("#objective")).to_have_text("95")

        mode.select_option("build")
        self.page.get_by_role("button", name="Reset", exact=True).click()
        expect(rows).to_have_count(0)
        graph = self.page.locator("#graph")
        graph.scroll_into_view_if_needed()
        box = graph.bounding_box()
        assert box is not None

        def click(x: int, y: int) -> None:
            self.page.mouse.click(
                box["x"] + x * box["width"] / 530,
                box["y"] + y * box["height"] / 300,
            )

        click(250, 150)
        click(120, 85)
        expect(rows).to_have_count(1)
        click(120, 85)
        click(90, 230)
        expect(rows).to_have_count(2)
        click(250, 150)
        click(90, 230)
        expect(rows).to_have_count(3)

        mode.select_option("edit")
        self.page.get_by_label("Item").select_option(label="c")
        value = self.page.get_by_label("Value", exact=True)
        value.fill("-6")
        apply = self.page.get_by_role("button", name="Apply", exact=True)
        apply.click()
        expect(rows.nth(0)).to_contain_text("6")
        self.page.get_by_label("Edit", exact=True).select_option("cost")
        self.page.get_by_label("Item").select_option(label="a → c")
        value.fill("-5")
        apply.click()
        expect(rows.nth(2)).to_contain_text("-5")

        mode.select_option("pivot")
        self.page.get_by_role("button", name="Optimal", exact=True).click()
        expect(self.page.get_by_role("alert")).to_contain_text("does not support")
        expect(self.page.locator("#score")).to_have_text("1")
        self.page.get_by_label("Entering arc").select_option(label="a → c")
        self.page.get_by_label("Leaving arc").select_option(label="b → c")
        self.page.get_by_role("button", name="Pivot", exact=True).click()
        expect(status).to_have_text("Basis updated.")
        expect(self.page.locator("#objective")).to_have_text("-30")
        self.page.get_by_role("button", name="Undo", exact=True).click()
        expect(self.page.locator("#objective")).to_have_text("0")
        expect(self.page.locator("#score")).to_have_text("3")
        self.page.set_viewport_size({"width": 390, "height": 844})
        self.assertTrue(
            self.page.evaluate("document.documentElement.scrollWidth <= innerWidth")
        )

    def test_runtime_failure_shows_retry(self) -> None:
        self.page.route("**/vendor/pyodide.js", lambda route: route.abort())
        self.page.goto(self.base_url)
        expect(self.page.get_by_role("alert")).to_contain_text("Python could not load")
        expect(self.page.get_by_role("button", name="Reload")).to_be_visible()

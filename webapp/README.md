Bookstore Web UI

This is a lightweight static web UI for the `BookstoreApp` demo.

Features
- Seeded sample inventory (ebooks, audiobooks, generic books)
- Category filter, search modes (title exact/contains, author contains, ISBN exact)
- Pagination: shows 8 items per page
- Numeric keypad: keys 1-8 select the item on the current page; 0 hides details (back); 9 goes to next page

Run locally

1) Serve with a simple HTTP server (Python 3):

```bash
cd webapp
python3 -m http.server 8000
# open http://localhost:8000 in your browser
```

2) Or just drop the `webapp/` folder into a web host or enable GitHub Pages for this repository (choose the `webapp/` folder as the site source or move files to `docs/`).

Notes
- This is a static frontend only; it does not talk to the Java app. It's intended as a demo UI that runs in-browser or via GitHub Pages.
 - This is a static frontend that will try to load `inventory.json` from the same directory. If you use the Java app and press `Export JSON`, it writes to `webapp/inventory.json` and the web UI will load it automatically when reloaded.
- If you want a backend API (to persist inventory), I can add a small Node/Express server or a JSON-file persistence feature next.

// Simple static web UI for the Bookstore inventory
// - Seeded data mirrors the desktop app
// - Category filter, search modes, pagination
// - Numeric keypad: 1-8 select item on page, 0 = back, 9 = next

const perPage = 8;
let inventory = [];
let filtered = [];
let currentPage = 0;
let currentCategory = 'All';

function seedInventory() {
  // minimal fields: type, title, author, isbn, fileSizeMB, durationSeconds
  const ebooks = [
    {title: 'Clean Code', author: 'Robert C. Martin', isbn: '9780132350884', fileSizeMB: 4.7},
    {title: 'Effective Java', author: 'Joshua Bloch', isbn: '9780134685991', fileSizeMB: 6.2},
    {title: 'Java: The Complete Reference', author: 'Herbert Schildt', isbn: '9781260440232', fileSizeMB: 12.4},
    {title: "You Don't Know JS", author: 'Kyle Simpson', isbn: '', fileSizeMB: 2.3},
    {title: 'Learning Python', author: 'Mark Lutz', isbn: '', fileSizeMB: 10.1},
    {title: 'Practical Vim', author: 'Drew Neil', isbn: '', fileSizeMB: 1.8},
    {title: 'The Rust Programming Language', author: 'Steve Klabnik', isbn: '', fileSizeMB: 3.5},
    {title: 'Kotlin in Action', author: 'Dmitry Jemerov', isbn: '', fileSizeMB: 5.2},
    {title: 'Modern C++ Cookbook', author: 'Marius Bancila', isbn: '', fileSizeMB: 8.1},
    {title: 'Domain-Driven Design', author: 'Eric Evans', isbn: '', fileSizeMB: 7.4}
  ].map(x => ({...x, type: 'Ebook'}));

  const audios = [
    {title: 'The Pragmatic Programmer', author: 'Andrew Hunt', isbn: '', durationSeconds: 3600*10},
    {title: 'Java Concurrency in Practice', author: 'Brian Goetz', isbn: '', durationSeconds: 3600*8},
    {title: 'Clean Architecture', author: 'Robert C. Martin', isbn: '', durationSeconds: 3600*7},
    {title: 'Refactoring (Audio)', author: 'Martin Fowler', isbn: '', durationSeconds: 3600*6},
    {title: 'The Mythical Man-Month', author: 'Frederick P. Brooks Jr.', isbn: '', durationSeconds: 3600*5},
    {title: 'Design Patterns (Audio)', author: 'Erich Gamma', isbn: '', durationSeconds: 3600*6},
    {title: 'Continuous Delivery', author: 'Jez Humble', isbn: '', durationSeconds: 3600*7},
    {title: 'Peopleware', author: 'Tom DeMarco', isbn: '', durationSeconds: 3600*4}
  ].map(x => ({...x, type: 'Audiobook'}));

  const books = [
    {title: 'Design Patterns', author: 'Erich Gamma', isbn: '9780201633610'},
    {title: 'Refactoring', author: 'Martin Fowler', isbn: '9780201485677'},
    {title: 'Head First Design Patterns', author: 'Eric Freeman', isbn: '9780596007126'},
    {title: 'Patterns of Enterprise Application Architecture', author: 'Martin Fowler', isbn: '9780321127426'},
    {title: 'The Mythical Man-Month', author: 'Frederick P. Brooks Jr.', isbn: '9780201835953'},
    {title: 'Continuous Delivery', author: 'Jez Humble', isbn: '9780321601919'},
    {title: 'Agile Software Development', author: 'Robert C. Martin', isbn: ''},
    {title: 'Working Effectively with Legacy Code', author: 'Michael Feathers', isbn: ''}
  ].map(x => ({...x, type: 'Generic Book'}));

  inventory = [...ebooks, ...audios, ...books];
}

function applyFilters() {
  const cat = currentCategory;
  const mode = document.getElementById('searchType').value;
  const q = document.getElementById('searchInput').value.trim().toLowerCase();

  filtered = inventory.filter(b => {
    if (cat !== 'All') {
      if (cat === 'Ebook' && b.type !== 'Ebook') return false;
      if (cat === 'Audiobook' && b.type !== 'Audiobook') return false;
      if (cat === 'Generic Book' && b.type !== 'Generic Book') return false;
    }
    if (!q) return true;

    if (mode === 'title_exact') return b.title.toLowerCase() === q;
    if (mode === 'title_contains') return b.title.toLowerCase().includes(q);
    if (mode === 'author_contains') return b.author.toLowerCase().includes(q);
    if (mode === 'isbn_exact') return b.isbn && b.isbn.toLowerCase() === q;
    return true;
  });

  currentPage = 0;
  renderPage();
}

function renderPage() {
  const list = document.getElementById('itemsList');
  const info = document.getElementById('pageInfo');
  list.innerHTML = '';
  const start = currentPage * perPage;
  const end = Math.min(start + perPage, filtered.length);
  info.textContent = `Showing ${start + 1}-${end} of ${filtered.length} (${currentCategory})`;

  for (let i = start; i < end; i++) {
    const idxOnPage = (i - start) + 1; // 1..perPage
    const item = filtered[i];
    const li = document.createElement('li');
    const left = document.createElement('div');
    left.className = 'meta';
    left.innerHTML = `<strong>${idxOnPage}) ${item.title}</strong><div>${item.author} ${item.isbn ? ' (ISBN: ' + item.isbn + ')' : ''}</div>`;
    const right = document.createElement('div');
    right.innerHTML = `<em>${item.type}</em>`;
    li.appendChild(left);
    li.appendChild(right);
    list.appendChild(li);
  }

  // hide detail
  document.getElementById('detail').classList.add('hidden');
}

function showDetailForIndex(n) {
  // n is 1..perPage
  const start = currentPage * perPage;
  const idx = start + (n - 1);
  if (idx < 0 || idx >= filtered.length) return;
  const b = filtered[idx];
  const d = document.getElementById('detail');
  d.classList.remove('hidden');
  d.innerHTML = formatDetail(b);
}

function formatDetail(b) {
  let out = `<h3>${b.title}</h3>`;
  out += `<div><strong>Author:</strong> ${b.author}</div>`;
  out += `<div><strong>Type:</strong> ${b.type}</div>`;
  out += `<div><strong>ISBN:</strong> ${b.isbn || 'N/A'}</div>`;
  if (b.type === 'Ebook') out += `<div><strong>File size:</strong> ${b.fileSizeMB} MB</div>`;
  if (b.type === 'Audiobook') out += `<div><strong>Duration:</strong> ${Math.floor(b.durationSeconds/60)}m ${b.durationSeconds%60}s</div>`;
  return out;
}

function setup() {
  // Try to load exported JSON from the Java app (webapp/inventory.json).
  // If present, the UI will show exported data; otherwise fall back to seeded data.
  fetch('inventory.json', { cache: 'no-store' })
    .then(res => {
      if (!res.ok) throw new Error('inventory.json not found');
      return res.json();
    })
    .then(data => {
      inventory = data.map(x => ({
        type: x.type || 'Generic Book',
        title: x.title || '',
        author: x.author || '',
        isbn: x.isbn || '',
        fileSizeMB: x.fileSizeMB || 0,
        durationSeconds: x.durationSeconds || 0
      }));
      filtered = inventory.slice();
      renderPage();
    })
    .catch(() => {
      seedInventory();
      // default filtered = all
      filtered = inventory.slice();
      renderPage();
    });
  document.getElementById('categorySelect').addEventListener('change', e => {
    currentCategory = e.target.value;
    applyFilters();
  });
  document.getElementById('searchBtn').addEventListener('click', () => applyFilters());
  document.getElementById('clearBtn').addEventListener('click', () => {
    document.getElementById('searchInput').value = '';
    document.getElementById('searchType').value = 'title_contains';
    document.getElementById('categorySelect').value = 'All';
    currentCategory = 'All';
    filtered = inventory.slice();
    currentPage = 0;
    renderPage();
  });

  // numeric keypad behavior
  document.querySelectorAll('.num').forEach(btn => {
    btn.addEventListener('click', () => {
      const val = btn.textContent.trim();
      if (val === '0') {
        // back to category selection (page 0)
        document.getElementById('detail').classList.add('hidden');
      } else if (val === '9') {
        // next page
        const maxPage = Math.max(0, Math.ceil(filtered.length / perPage) - 1);
        if (currentPage < maxPage) {
          currentPage++;
          renderPage();
        } else {
          // wrap to 0
          currentPage = 0;
          renderPage();
        }
      } else {
        const n = parseInt(val, 10);
        showDetailForIndex(n);
      }
    });
  });

  // keyboard support: 0-9
  window.addEventListener('keydown', (ev) => {
    if (ev.key >= '0' && ev.key <= '9') {
      document.querySelectorAll('.num').forEach(b => { if (b.textContent.trim() === ev.key) b.classList.add('active'); });
      setTimeout(()=>document.querySelectorAll('.num').forEach(b => b.classList.remove('active')), 100);
      const key = ev.key;
      if (key === '0') {
        document.getElementById('detail').classList.add('hidden');
      } else if (key === '9') {
        const maxPage = Math.max(0, Math.ceil(filtered.length / perPage) - 1);
        if (currentPage < maxPage) currentPage++; else currentPage = 0;
        renderPage();
      } else {
        const n = parseInt(key, 10);
        showDetailForIndex(n);
      }
    }
  });

  renderPage();
}

// Initialize when DOM ready
if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', setup); else setup();

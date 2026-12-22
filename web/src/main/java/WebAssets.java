/**
 * Frontend CSS and JavaScript assets for CineBook Web.
 * Zero external runtime dependencies: works offline and cleanly inside Docker/Render.
 */
class WebAssets {
    static final String CSS = """
            :root {
              --bg: #09090f;
              --bg-elev: #11111a;
              --glass: rgba(20, 20, 30, 0.74);
              --glass-strong: rgba(16, 16, 25, 0.90);
              --glass-hover: rgba(30, 30, 44, 0.86);
              --border: rgba(255, 255, 255, 0.08);
              --border-strong: rgba(255, 255, 255, 0.15);
              --ink: #f5f5f8;
              --ink-soft: #c7c7d6;
              --muted: #8b8ba3;
              --red: #e50914;
              --red-hi: #ff2a36;
              --red-soft: rgba(229, 9, 20, 0.15);
              --gold: #f5b942;
              --gold-deep: #d98f16;
              --gold-soft: rgba(245, 185, 66, 0.14);
              --green: #22c55e;
              --green-soft: rgba(34, 197, 94, 0.14);
              --blue: #60a5fa;
              --blue-soft: rgba(96, 165, 250, 0.14);
              --seat-avail: #153126;
              --seat-avail-bd: rgba(34, 197, 94, 0.44);
              --seat-booked: #421b22;
              --seat-booked-bd: rgba(239, 68, 68, 0.42);
              --shadow: 0 20px 48px rgba(0, 0, 0, 0.46);
              --shadow-sm: 0 8px 22px rgba(0, 0, 0, 0.32);
              --radius: 18px;
              --radius-sm: 12px;
              --font: 'Plus Jakarta Sans', 'Segoe UI', system-ui, -apple-system, sans-serif;
              --display: 'Space Grotesk', 'Plus Jakarta Sans', 'Segoe UI', system-ui, sans-serif;
              --mono: 'JetBrains Mono', 'Cascadia Code', 'Consolas', ui-monospace, monospace;
            }

            *, *::before, *::after { box-sizing: border-box; }
            html { scroll-behavior: smooth; color-scheme: dark; }

            body {
              margin: 0;
              min-height: 100vh;
              font-family: var(--font);
              color: var(--ink);
              background-color: var(--bg);
              background-image:
                radial-gradient(ellipse 80% 55% at 10% -8%, rgba(229, 9, 20, 0.16), transparent 60%),
                radial-gradient(ellipse 65% 50% at 92% 108%, rgba(245, 185, 66, 0.11), transparent 58%),
                radial-gradient(ellipse 50% 45% at 50% 50%, rgba(30, 32, 60, 0.25), transparent 70%);
              background-attachment: fixed;
              line-height: 1.5;
              -webkit-font-smoothing: antialiased;
              overflow-x: hidden;
            }

            body::before {
              content: '';
              position: fixed;
              inset: 0;
              pointer-events: none;
              z-index: 0;
              background-image:
                linear-gradient(rgba(255,255,255,0.015) 1px, transparent 1px),
                linear-gradient(90deg, rgba(255,255,255,0.015) 1px, transparent 1px);
              background-size: 48px 48px;
              mask-image: radial-gradient(circle at 50% 30%, black 20%, transparent 80%);
            }

            a { color: var(--gold); text-decoration: none; transition: color 0.18s ease; }
            a:hover { color: #ffd477; }

            h1, h2, h3, h4 {
              font-family: var(--display);
              letter-spacing: -0.025em;
              margin: 0;
              line-height: 1.18;
            }

            .num { font-variant-numeric: tabular-nums; }
            .mono { font-family: var(--mono); }
            .muted { color: var(--muted); }
            .soft { color: var(--ink-soft); }
            .sr-only {
              position: absolute; width: 1px; height: 1px; padding: 0;
              margin: -1px; overflow: hidden; clip: rect(0,0,0,0); border: 0;
            }

            /* ===== NAVBAR ===== */
            .nav-wrap {
              position: sticky;
              top: 0;
              z-index: 40;
              background: rgba(9, 9, 15, 0.78);
              backdrop-filter: blur(18px);
              -webkit-backdrop-filter: blur(18px);
              border-bottom: 1px solid var(--border);
            }
            nav.topbar {
              max-width: 1180px;
              margin: 0 auto;
              padding: 12px 20px;
              display: flex;
              align-items: center;
              gap: 14px;
              flex-wrap: wrap;
            }
            .brand {
              display: inline-flex;
              align-items: center;
              gap: 10px;
              font-family: var(--display);
              font-weight: 700;
              font-size: 19px;
              letter-spacing: 0.04em;
              color: var(--ink);
              margin-right: auto;
              white-space: nowrap;
            }
            .brand:hover { color: var(--ink); }
            .brand-mark {
              width: 34px;
              height: 34px;
              border-radius: 10px;
              display: grid;
              place-items: center;
              background: linear-gradient(135deg, #ff2a36, #b80610);
              box-shadow: 0 6px 20px rgba(229, 9, 20, 0.36);
              flex-shrink: 0;
            }
            .brand-accent { color: var(--red-hi); }

            .nav-links {
              display: flex;
              align-items: center;
              gap: 6px;
              flex-wrap: wrap;
            }
            .nav-link {
              display: inline-flex;
              align-items: center;
              gap: 7px;
              padding: 8px 14px;
              border-radius: 10px;
              color: var(--ink-soft);
              font-size: 14px;
              font-weight: 500;
              border: 1px solid transparent;
              transition: background 0.18s ease, color 0.18s ease, border-color 0.18s ease;
            }
            .nav-link:hover {
              background: rgba(255, 255, 255, 0.06);
              color: var(--ink);
            }
            .nav-link.active {
              background: rgba(229, 9, 20, 0.14);
              color: #fff;
              border-color: rgba(229, 9, 20, 0.34);
            }

            .nav-user {
              display: flex;
              align-items: center;
              gap: 10px;
              padding-left: 10px;
              border-left: 1px solid var(--border);
            }
            .user-pill {
              display: inline-flex;
              align-items: center;
              gap: 8px;
              padding: 4px 10px 4px 4px;
              background: rgba(255, 255, 255, 0.045);
              border: 1px solid var(--border);
              border-radius: 999px;
              font-size: 13px;
            }
            .avatar {
              width: 26px;
              height: 26px;
              border-radius: 50%;
              display: grid;
              place-items: center;
              background: linear-gradient(135deg, rgba(245, 185, 66, 0.25), rgba(229, 9, 20, 0.3));
              color: var(--gold);
              font-weight: 700;
              font-size: 12px;
            }
            .role-tag {
              font-size: 10px;
              font-weight: 700;
              letter-spacing: 0.06em;
              padding: 2px 7px;
              border-radius: 999px;
              background: rgba(255,255,255,0.08);
              color: var(--ink-soft);
            }
            .role-tag.admin { background: var(--gold-soft); color: var(--gold); }
            nav form { margin: 0; }

            /* ===== LAYOUT ===== */
            main.container {
              position: relative;
              z-index: 1;
              max-width: 1180px;
              margin: 0 auto;
              padding: 28px 20px 64px;
              animation: fadeUp 0.36s ease-out both;
            }

            .page-head {
              display: flex;
              align-items: flex-end;
              justify-content: space-between;
              gap: 16px;
              flex-wrap: wrap;
              margin-bottom: 22px;
            }
            .page-head h1 { font-size: clamp(24px, 3vw, 34px); }
            .page-head p { margin: 6px 0 0; color: var(--muted); font-size: 14.5px; }

            .eyebrow {
              display: inline-flex;
              align-items: center;
              gap: 7px;
              font-size: 11.5px;
              font-weight: 700;
              letter-spacing: 0.12em;
              text-transform: uppercase;
              color: var(--gold);
              margin-bottom: 8px;
            }
            .dot-live {
              width: 7px; height: 7px; border-radius: 50%;
              background: var(--red-hi);
              box-shadow: 0 0 10px var(--red-hi);
              animation: pulse 2s ease-in-out infinite;
            }

            /* ===== GLASS CARDS ===== */
            .card {
              background: var(--glass);
              backdrop-filter: blur(18px);
              -webkit-backdrop-filter: blur(18px);
              border: 1px solid var(--border);
              border-radius: var(--radius);
              padding: 22px;
              box-shadow: var(--shadow-sm), inset 0 1px 0 rgba(255, 255, 255, 0.06);
              margin-bottom: 18px;
              transition: border-color 0.22s ease, transform 0.22s ease, background 0.22s ease;
            }
            .card.hoverable:hover {
              border-color: var(--border-strong);
              background: var(--glass-hover);
              transform: translateY(-2px);
            }
            .card-head {
              display: flex;
              align-items: center;
              justify-content: space-between;
              gap: 12px;
              flex-wrap: wrap;
              margin-bottom: 16px;
            }
            .card-head h2, .card-head h3 { font-size: 18px; }

            /* ===== BUTTONS ===== */
            .btn {
              display: inline-flex;
              align-items: center;
              justify-content: center;
              gap: 8px;
              padding: 10px 18px;
              border-radius: 11px;
              border: 1px solid transparent;
              background: linear-gradient(135deg, #f01b26, #c70812);
              color: #fff;
              font-family: var(--font);
              font-size: 14px;
              font-weight: 600;
              cursor: pointer;
              text-decoration: none;
              white-space: nowrap;
              box-shadow: 0 8px 22px rgba(229, 9, 20, 0.28), inset 0 1px 0 rgba(255, 255, 255, 0.2);
              transition: transform 0.16s ease, box-shadow 0.18s ease, background 0.18s ease, opacity 0.18s ease;
            }
            .btn:hover:not(:disabled) {
              color: #fff;
              background: linear-gradient(135deg, #ff2e39, #d60a15);
              transform: translateY(-1px);
              box-shadow: 0 12px 26px rgba(229, 9, 20, 0.38);
            }
            .btn:active:not(:disabled) { transform: translateY(0); }
            .btn:disabled { opacity: 0.45; cursor: not-allowed; box-shadow: none; }

            .btn.gold {
              background: linear-gradient(135deg, #f8c652, #df9315);
              color: #161006;
              box-shadow: 0 8px 22px rgba(245, 185, 66, 0.26), inset 0 1px 0 rgba(255, 255, 255, 0.38);
            }
            .btn.gold:hover:not(:disabled) {
              color: #161006;
              background: linear-gradient(135deg, #ffd16a, #e89d1c);
              box-shadow: 0 12px 26px rgba(245, 185, 66, 0.36);
            }

            .btn.alt {
              background: rgba(255, 255, 255, 0.06);
              border-color: var(--border-strong);
              color: var(--ink);
              box-shadow: none;
            }
            .btn.alt:hover:not(:disabled) {
              background: rgba(255, 255, 255, 0.11);
              color: #fff;
              box-shadow: none;
            }

            .btn.danger {
              background: rgba(239, 68, 68, 0.14);
              border-color: rgba(239, 68, 68, 0.35);
              color: #fca5a5;
              box-shadow: none;
            }
            .btn.danger:hover:not(:disabled) {
              background: rgba(239, 68, 68, 0.24);
              border-color: rgba(239, 68, 68, 0.55);
              color: #fff;
            }

            .btn.sm { padding: 7px 12px; font-size: 13px; border-radius: 9px; }
            .btn.lg { padding: 13px 22px; font-size: 15px; border-radius: 12px; }
            .btn.block { width: 100%; }

            .btn:focus-visible, input:focus-visible, select:focus-visible, .seat:focus-within {
              outline: 2px solid var(--gold);
              outline-offset: 2px;
            }

            /* ===== FORMS ===== */
            label.field {
              display: block;
              margin: 12px 0;
              color: var(--ink-soft);
              font-size: 13px;
              font-weight: 500;
            }
            input, select {
              width: 100%;
              margin-top: 6px;
              padding: 11px 14px;
              border-radius: 11px;
              border: 1px solid rgba(255, 255, 255, 0.11);
              background: rgba(10, 10, 16, 0.78);
              color: var(--ink);
              font-family: var(--font);
              font-size: 14px;
              transition: border-color 0.18s ease, box-shadow 0.18s ease, background 0.18s ease;
            }
            input::placeholder { color: #64647a; }
            input:hover:not(:disabled), select:hover:not(:disabled) {
              border-color: rgba(255, 255, 255, 0.22);
            }
            input:focus, select:focus {
              outline: none;
              border-color: var(--gold);
              box-shadow: 0 0 0 3px rgba(245, 185, 66, 0.16);
              background: rgba(14, 14, 22, 0.96);
            }
            input:disabled, select:disabled {
              opacity: 0.5;
              cursor: not-allowed;
            }
            select option { background: #13131f; color: var(--ink); }

            .pw-wrap { position: relative; }
            .pw-wrap input { padding-right: 44px; }
            .pw-toggle {
              position: absolute;
              right: 8px;
              top: calc(50% + 3px);
              transform: translateY(-50%);
              background: transparent;
              border: 0;
              color: var(--muted);
              cursor: pointer;
              padding: 6px;
              border-radius: 7px;
              display: grid;
              place-items: center;
              transition: color 0.16s ease, background 0.16s ease;
            }
            .pw-toggle:hover { color: var(--ink); background: rgba(255,255,255,0.06); }

            .form-grid {
              display: grid;
              grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
              gap: 12px;
            }
            .form-grid label.field { margin: 4px 0; }

            /* ===== AUTH PAGES ===== */
            .auth-shell {
              min-height: calc(100vh - 140px);
              display: grid;
              place-items: center;
              padding: 20px 0;
            }
            .auth-card {
              width: 100%;
              max-width: 440px;
              position: relative;
              padding: 34px 30px;
              border-radius: 24px;
              background: rgba(18, 18, 27, 0.8);
              backdrop-filter: blur(24px);
              border: 1px solid rgba(255, 255, 255, 0.1);
              box-shadow: 0 30px 70px rgba(0, 0, 0, 0.62), inset 0 1px 0 rgba(255, 255, 255, 0.09);
            }
            .auth-card::before {
              content: '';
              position: absolute;
              inset: -1px;
              border-radius: 24px;
              padding: 1px;
              background: linear-gradient(145deg, rgba(229, 9, 20, 0.45), transparent 40%, rgba(245, 185, 66, 0.35));
              -webkit-mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
              -webkit-mask-composite: xor;
              mask-composite: exclude;
              pointer-events: none;
            }
            .auth-logo {
              display: flex;
              align-items: center;
              gap: 12px;
              margin-bottom: 18px;
            }
            .auth-logo .brand-mark { width: 42px; height: 42px; border-radius: 12px; }
            .auth-card h1 { font-size: 26px; margin-bottom: 6px; }
            .auth-sub { color: var(--muted); font-size: 14px; margin: 0 0 22px; }
            .auth-foot {
              margin-top: 20px;
              padding-top: 16px;
              border-top: 1px solid var(--border);
              text-align: center;
              font-size: 13.5px;
              color: var(--muted);
            }
            .inline-alert {
              display: flex;
              align-items: flex-start;
              gap: 10px;
              padding: 11px 13px;
              border-radius: 11px;
              font-size: 13.5px;
              margin-bottom: 16px;
              border: 1px solid;
            }
            .inline-alert.err {
              background: rgba(239, 68, 68, 0.12);
              border-color: rgba(239, 68, 68, 0.34);
              color: #fecaca;
            }
            .inline-alert.ok {
              background: rgba(34, 197, 94, 0.12);
              border-color: rgba(34, 197, 94, 0.34);
              color: #bbf7d0;
            }
            .demo-box {
              margin-top: 16px;
              padding: 11px 14px;
              border-radius: 12px;
              background: rgba(245, 185, 66, 0.08);
              border: 1px dashed rgba(245, 185, 66, 0.35);
              display: flex;
              align-items: center;
              justify-content: space-between;
              gap: 10px;
              flex-wrap: wrap;
              font-size: 12.5px;
              color: var(--ink-soft);
            }
            .demo-box code {
              font-family: var(--mono);
              color: var(--gold);
              font-size: 12px;
            }

            /* ===== HERO & FILTER BAR (MOVIES) ===== */
            .hero {
              position: relative;
              overflow: hidden;
              border-radius: 22px;
              padding: 30px 28px;
              margin-bottom: 24px;
              background:
                radial-gradient(circle at 85% 20%, rgba(229, 9, 20, 0.28), transparent 46%),
                radial-gradient(circle at 18% 90%, rgba(245, 185, 66, 0.14), transparent 44%),
                linear-gradient(135deg, rgba(24, 24, 36, 0.92), rgba(14, 14, 22, 0.88));
              border: 1px solid rgba(255, 255, 255, 0.09);
              box-shadow: var(--shadow);
              display: flex;
              align-items: flex-end;
              justify-content: space-between;
              gap: 20px;
              flex-wrap: wrap;
            }
            .hero h1 { font-size: clamp(26px, 3.6vw, 40px); max-width: 580px; }
            .hero p { margin: 8px 0 0; color: var(--ink-soft); max-width: 520px; font-size: 15px; }
            .hero-stats {
              display: flex;
              gap: 14px;
              flex-wrap: wrap;
            }
            .hero-stat {
              min-width: 104px;
              padding: 12px 16px;
              border-radius: 14px;
              background: rgba(0, 0, 0, 0.34);
              border: 1px solid rgba(255, 255, 255, 0.08);
            }
            .hero-stat strong {
              display: block;
              font-family: var(--display);
              font-size: 24px;
              color: var(--ink);
            }
            .hero-stat span { font-size: 12px; color: var(--muted); }

            .toolbar {
              display: flex;
              align-items: center;
              justify-content: space-between;
              gap: 14px;
              flex-wrap: wrap;
              margin-bottom: 20px;
            }
            .search-box {
              position: relative;
              flex: 1;
              min-width: 220px;
              max-width: 360px;
            }
            .search-box svg {
              position: absolute;
              left: 13px;
              top: 50%;
              transform: translateY(-50%);
              color: var(--muted);
              pointer-events: none;
            }
            .search-box input { margin: 0; padding-left: 38px; border-radius: 999px; }

            .pill-group { display: flex; gap: 7px; flex-wrap: wrap; }
            .filter-pill {
              padding: 7px 14px;
              border-radius: 999px;
              border: 1px solid var(--border-strong);
              background: rgba(255, 255, 255, 0.04);
              color: var(--ink-soft);
              font-family: var(--font);
              font-size: 13px;
              font-weight: 500;
              cursor: pointer;
              transition: all 0.16s ease;
            }
            .filter-pill:hover { background: rgba(255, 255, 255, 0.09); color: #fff; }
            .filter-pill.active {
              background: var(--red);
              border-color: var(--red);
              color: #fff;
              box-shadow: 0 4px 14px rgba(229, 9, 20, 0.34);
            }

            /* ===== MOVIE GRID ===== */
            .movie-grid {
              display: grid;
              grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
              gap: 20px;
            }
            .movie-card {
              background: var(--glass);
              backdrop-filter: blur(18px);
              border: 1px solid var(--border);
              border-radius: 20px;
              overflow: hidden;
              display: flex;
              flex-direction: column;
              box-shadow: var(--shadow-sm);
              transition: transform 0.24s ease, border-color 0.24s ease, box-shadow 0.24s ease;
            }
            .movie-card:hover {
              transform: translateY(-5px);
              border-color: rgba(255, 255, 255, 0.18);
              box-shadow: 0 24px 50px rgba(0, 0, 0, 0.56);
            }
            .poster {
              position: relative;
              height: 156px;
              padding: 18px;
              display: flex;
              flex-direction: column;
              justify-content: space-between;
              overflow: hidden;
            }
            .poster-art {
              position: absolute;
              inset: 0;
              z-index: 0;
              width: 100%;
              height: 100%;
              object-fit: cover;
              opacity: 0.72;
            }
            .poster::after {
              content: '';
              position: absolute;
              inset: 0;
              z-index: 1;
              background: linear-gradient(to top, rgba(16, 16, 25, 0.92), transparent 62%);
              pointer-events: none;
            }
            .poster.g-scifi {
              background: radial-gradient(circle at 80% 18%, rgba(56, 189, 248, 0.45), transparent 50%),
                          radial-gradient(circle at 20% 80%, rgba(99, 102, 241, 0.42), transparent 55%),
                          #10152b;
            }
            .poster.g-action {
              background: radial-gradient(circle at 78% 18%, rgba(249, 115, 22, 0.48), transparent 48%),
                          radial-gradient(circle at 18% 75%, rgba(229, 9, 20, 0.46), transparent 58%),
                          #1f1014;
            }
            .poster.g-comedy {
              background: radial-gradient(circle at 82% 20%, rgba(245, 185, 66, 0.5), transparent 50%),
                          radial-gradient(circle at 22% 82%, rgba(168, 85, 247, 0.35), transparent 58%),
                          #1f1826;
            }
            .poster.g-drama {
              background: radial-gradient(circle at 80% 20%, rgba(45, 212, 191, 0.42), transparent 52%),
                          radial-gradient(circle at 20% 78%, rgba(16, 185, 129, 0.35), transparent 56%),
                          #0f1f1d;
            }
            .poster.g-horror {
              background: radial-gradient(circle at 75% 22%, rgba(185, 28, 28, 0.55), transparent 50%),
                          radial-gradient(circle at 25% 80%, rgba(88, 28, 135, 0.35), transparent 55%),
                          #140b0e;
            }
            .poster.g-default {
              background: radial-gradient(circle at 80% 22%, rgba(229, 9, 20, 0.36), transparent 52%),
                          radial-gradient(circle at 20% 80%, rgba(245, 185, 66, 0.28), transparent 55%),
                          #161626;
            }
            .poster-top {
              position: relative;
              z-index: 2;
              display: flex;
              align-items: center;
              justify-content: space-between;
              gap: 8px;
            }
            .poster-monogram {
              position: relative;
              z-index: 2;
              font-family: var(--display);
              font-size: 22px;
              font-weight: 700;
              color: #fff;
              text-shadow: 0 2px 18px rgba(0, 0, 0, 0.55);
            }
            .poster-wm {
              position: absolute;
              right: -6px;
              bottom: -16px;
              z-index: 1;
              font-family: var(--display);
              font-weight: 800;
              font-size: 112px;
              line-height: 1;
              color: rgba(255, 255, 255, 0.06);
              user-select: none;
              pointer-events: none;
            }
            .badge {
              display: inline-flex;
              align-items: center;
              gap: 5px;
              padding: 4px 10px;
              border-radius: 999px;
              font-size: 11.5px;
              font-weight: 600;
              background: rgba(0, 0, 0, 0.45);
              border: 1px solid rgba(255, 255, 255, 0.14);
              color: var(--ink);
              backdrop-filter: blur(8px);
            }
            .badge.gold { background: var(--gold-soft); border-color: rgba(245, 185, 66, 0.36); color: var(--gold); }
            .badge.green { background: var(--green-soft); border-color: rgba(34, 197, 94, 0.36); color: #86efac; }
            .badge.red { background: var(--red-soft); border-color: rgba(239, 68, 68, 0.36); color: #fca5a5; }
            .badge.blue { background: var(--blue-soft); border-color: rgba(96, 165, 250, 0.36); color: #bfdbfe; }

            .movie-body {
              padding: 18px 20px 20px;
              display: flex;
              flex-direction: column;
              gap: 14px;
              flex: 1;
            }
            .movie-meta {
              display: flex;
              align-items: center;
              gap: 10px;
              font-size: 12.5px;
              color: var(--muted);
            }
            .showtimes-label {
              font-size: 11px;
              text-transform: uppercase;
              letter-spacing: 0.1em;
              font-weight: 700;
              color: var(--muted);
            }
            .showtime-list {
              display: flex;
              flex-direction: column;
              gap: 8px;
            }
            .show-chip {
              display: flex;
              align-items: center;
              justify-content: space-between;
              gap: 10px;
              padding: 11px 14px;
              border-radius: 12px;
              background: rgba(255, 255, 255, 0.045);
              border: 1px solid rgba(255, 255, 255, 0.09);
              color: var(--ink);
              transition: all 0.18s ease;
            }
            .show-chip:hover {
              background: rgba(245, 185, 66, 0.12);
              border-color: rgba(245, 185, 66, 0.48);
              color: #fff;
              transform: translateX(3px);
            }
            .show-chip .st-theatre {
              display: block;
              margin-bottom: 2px;
              color: var(--gold);
              font-size: 10.5px;
              font-weight: 700;
              letter-spacing: 0.025em;
            }
            .show-chip .st-time { font-weight: 600; font-size: 13.5px; display: block; }
            .show-chip .st-avail { font-size: 11.5px; color: var(--muted); display: flex; align-items: center; gap: 5px; }
            .show-chip .st-avail.low { color: var(--gold); }
            .show-chip .st-avail.sold { color: #fca5a5; }
            .show-chip .st-price {
              font-family: var(--display);
              font-weight: 700;
              font-size: 14.5px;
              color: var(--gold);
              white-space: nowrap;
            }
            .show-chip.soldout { opacity: 0.56; }

            /* ===== SEAT MAP & BOOKING ===== */
            .back-link {
              display: inline-flex;
              align-items: center;
              gap: 7px;
              color: var(--muted);
              font-size: 13.5px;
              font-weight: 500;
              margin-bottom: 14px;
            }
            .back-link:hover { color: var(--ink); }

            .booking-layout {
              display: grid;
              grid-template-columns: minmax(0, 1.45fr) minmax(300px, 0.9fr);
              gap: 22px;
              align-items: start;
            }
            .theater-card {
              padding: 26px 24px 24px;
              position: relative;
            }
            .theater-header {
              display: flex;
              align-items: flex-start;
              justify-content: space-between;
              gap: 14px;
              flex-wrap: wrap;
              margin-bottom: 22px;
            }
            .theater-header h1 { font-size: clamp(22px, 2.8vw, 30px); }
            .theater-meta {
              display: flex;
              gap: 8px;
              flex-wrap: wrap;
              margin-top: 8px;
            }

            /* Curved Screen Banner */
            .screen-stage {
              position: relative;
              max-width: 560px;
              margin: 8px auto 30px;
              text-align: center;
              padding-bottom: 10px;
            }
            .screen-svg {
              width: 100%;
              height: 46px;
              display: block;
              overflow: visible;
              filter: drop-shadow(0 0 18px rgba(245, 185, 66, 0.28));
            }
            .screen-glow {
              position: absolute;
              left: 10%;
              right: 10%;
              top: 12px;
              height: 52px;
              background: linear-gradient(to bottom, rgba(245, 185, 66, 0.16), rgba(229, 9, 20, 0.04) 55%, transparent);
              clip-path: polygon(6% 0%, 94% 0%, 100% 100%, 0% 100%);
              pointer-events: none;
              animation: shimmerBeam 4.5s ease-in-out infinite;
            }
            .screen-label {
              margin-top: -12px;
              font-size: 11px;
              font-weight: 700;
              letter-spacing: 0.34em;
              color: var(--ink-soft);
              text-transform: uppercase;
              position: relative;
              z-index: 2;
            }

            /* Auditorium Grid */
            .seat-scroll { overflow-x: auto; padding: 6px 2px 10px; }
            .seat-auditorium {
              min-width: 470px;
              max-width: 570px;
              margin: 0 auto;
              display: flex;
              flex-direction: column;
              gap: 10px;
            }
            .seat-row {
              display: grid;
              grid-template-columns: 28px repeat(4, minmax(38px, 1fr)) 22px repeat(4, minmax(38px, 1fr)) 28px;
              gap: 8px;
              align-items: center;
            }
            .seat-col-head {
              text-align: center;
              font-family: var(--mono);
              font-size: 11px;
              color: var(--muted);
              padding-bottom: 2px;
            }
            .row-label {
              font-family: var(--mono);
              font-size: 12px;
              font-weight: 700;
              color: var(--muted);
              text-align: center;
            }
            .aisle-gap { height: 1px; }

            .seat {
              position: relative;
              margin: 0;
              display: block;
              cursor: pointer;
              user-select: none;
            }
            .seat input {
              position: absolute;
              opacity: 0;
              width: 1px;
              height: 1px;
              pointer-events: none;
            }
            .seat-box {
              position: relative;
              display: flex;
              align-items: center;
              justify-content: center;
              height: 40px;
              border-radius: 11px 11px 6px 6px;
              background: linear-gradient(180deg, #194232, #122d22);
              border: 1px solid var(--seat-avail-bd);
              color: #b7f5d0;
              font-family: var(--mono);
              font-size: 11.5px;
              font-weight: 600;
              box-shadow: inset 0 -4px 0 rgba(0, 0, 0, 0.32), 0 4px 10px rgba(0, 0, 0, 0.22);
              transition: transform 0.15s ease, background 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease, color 0.18s ease;
            }
            .seat-box::before {
              content: '';
              position: absolute;
              top: 3px;
              left: 20%;
              right: 20%;
              height: 3px;
              border-radius: 99px;
              background: rgba(255, 255, 255, 0.18);
            }
            .seat:hover input:not(:disabled) + .seat-box {
              transform: translateY(-3px) scale(1.06);
              background: linear-gradient(180deg, #215943, #173d2e);
              border-color: rgba(74, 222, 128, 0.8);
              color: #fff;
              box-shadow: inset 0 -4px 0 rgba(0, 0, 0, 0.3), 0 8px 18px rgba(34, 197, 94, 0.24);
            }
            .seat input:checked + .seat-box {
              background: linear-gradient(180deg, #ffd166, #d99118);
              border-color: #fde68a;
              color: #171005;
              box-shadow: inset 0 -4px 0 rgba(120, 68, 4, 0.35), 0 0 18px rgba(245, 185, 66, 0.45);
              animation: seatPop 0.22s ease-out;
            }
            .seat input:checked + .seat-box::before {
              background: rgba(255, 255, 255, 0.45);
            }
            .seat.is-booked { cursor: not-allowed; }
            .seat input:disabled + .seat-box {
              background:
                repeating-linear-gradient(-45deg, rgba(239, 68, 68, 0.18) 0 4px, transparent 4px 8px),
                linear-gradient(180deg, #4b1d25, #321218);
              border-color: var(--seat-booked-bd);
              color: rgba(252, 165, 165, 0.65);
              box-shadow: inset 0 -3px 0 rgba(0, 0, 0, 0.38);
            }

            .legend-row {
              display: flex;
              align-items: center;
              justify-content: center;
              gap: 18px;
              flex-wrap: wrap;
              margin-top: 22px;
              padding-top: 16px;
              border-top: 1px solid var(--border);
              font-size: 13px;
              color: var(--ink-soft);
            }
            .legend-item { display: inline-flex; align-items: center; gap: 8px; }
            .legend-swatch {
              width: 18px; height: 16px;
              border-radius: 5px 5px 3px 3px;
              display: inline-block;
              border: 1px solid;
            }
            .legend-swatch.avail { background: #183d2e; border-color: var(--seat-avail-bd); }
            .legend-swatch.sel { background: linear-gradient(180deg, #ffd166, #d99118); border-color: #fde68a; }
            .legend-swatch.booked {
              background: repeating-linear-gradient(-45deg, rgba(239, 68, 68, 0.25) 0 3px, transparent 3px 6px), #421b22;
              border-color: var(--seat-booked-bd);
            }
            .occ-bar {
              height: 5px;
              border-radius: 999px;
              background: rgba(255, 255, 255, 0.08);
              overflow: hidden;
              margin-top: 14px;
            }
            .occ-bar > span {
              display: block;
              height: 100%;
              border-radius: 999px;
              background: linear-gradient(90deg, var(--green), var(--gold), var(--red));
              transition: width 0.3s ease;
            }

            /* Dynamic Seat Hover Tooltip */
            .seat-tooltip {
              position: fixed;
              z-index: 90;
              pointer-events: none;
              opacity: 0;
              transform: translate(-50%, -100%) translateY(-8px) scale(0.96);
              transition: opacity 0.14s ease, transform 0.14s ease;
              background: rgba(14, 14, 22, 0.96);
              backdrop-filter: blur(12px);
              border: 1px solid var(--border-strong);
              border-radius: 11px;
              padding: 8px 12px;
              font-size: 12px;
              color: var(--ink);
              white-space: nowrap;
              box-shadow: 0 12px 32px rgba(0, 0, 0, 0.55);
            }
            .seat-tooltip.show {
              opacity: 1;
              transform: translate(-50%, -100%) translateY(-12px) scale(1);
            }
            .seat-tooltip::after {
              content: '';
              position: absolute;
              left: 50%;
              bottom: -5px;
              width: 9px; height: 9px;
              background: rgba(14, 14, 22, 0.96);
              border-right: 1px solid var(--border-strong);
              border-bottom: 1px solid var(--border-strong);
              transform: translateX(-50%) rotate(45deg);
            }
            .seat-tooltip strong { font-family: var(--mono); color: #fff; }
            .seat-tooltip .tt-status {
              margin-left: 6px;
              padding: 1px 6px;
              border-radius: 999px;
              font-size: 10.5px;
              font-weight: 700;
            }
            .tt-status.avail { background: var(--green-soft); color: #86efac; }
            .tt-status.sel { background: var(--gold-soft); color: var(--gold); }
            .tt-status.booked { background: var(--red-soft); color: #fca5a5; }
            .seat-tooltip .tt-sub { display: block; color: var(--muted); margin-top: 2px; font-size: 11px; }

            /* Booking Summary Panel */
            .summary-card { position: sticky; top: 82px; }
            .seat-chips {
              display: flex;
              flex-wrap: wrap;
              gap: 6px;
              min-height: 36px;
              align-items: center;
            }
            .chip {
              display: inline-flex;
              align-items: center;
              gap: 5px;
              padding: 4px 10px;
              border-radius: 8px;
              font-family: var(--mono);
              font-size: 12px;
              font-weight: 600;
              background: rgba(255, 255, 255, 0.07);
              border: 1px solid var(--border-strong);
              color: var(--ink);
            }
            .chip.gold {
              background: var(--gold-soft);
              border-color: rgba(245, 185, 66, 0.42);
              color: var(--gold);
            }
            .chip.removable { cursor: pointer; transition: background 0.14s ease; }
            .chip.removable:hover { background: rgba(245, 185, 66, 0.28); }
            .chip-empty {
              width: 100%;
              padding: 10px 12px;
              border-radius: 10px;
              border: 1px dashed rgba(255, 255, 255, 0.14);
              color: var(--muted);
              font-size: 12.5px;
              text-align: center;
            }

            .calc-box {
              margin: 16px 0;
              padding: 14px;
              border-radius: 13px;
              background: rgba(0, 0, 0, 0.3);
              border: 1px solid var(--border);
            }
            .calc-row {
              display: flex;
              align-items: center;
              justify-content: space-between;
              padding: 5px 0;
              font-size: 13.5px;
              color: var(--ink-soft);
            }
            .calc-divider {
              height: 1px;
              background: var(--border-strong);
              margin: 8px 0;
            }
            .calc-total {
              display: flex;
              align-items: baseline;
              justify-content: space-between;
              font-family: var(--display);
            }
            .calc-total span { font-size: 14px; font-weight: 600; color: var(--ink); }
            .calc-total strong { font-size: 24px; color: var(--gold); }

            /* Segmented Payment Modes */
            .pay-tabs {
              display: grid;
              grid-template-columns: repeat(3, 1fr);
              gap: 8px;
              margin-top: 6px;
            }
            .pay-tab {
              padding: 10px 8px;
              border-radius: 11px;
              border: 1px solid var(--border-strong);
              background: rgba(255, 255, 255, 0.04);
              color: var(--ink-soft);
              font-family: var(--font);
              font-size: 13px;
              font-weight: 600;
              cursor: pointer;
              display: flex;
              flex-direction: column;
              align-items: center;
              gap: 4px;
              transition: all 0.16s ease;
            }
            .pay-tab:hover { background: rgba(255, 255, 255, 0.08); color: #fff; }
            .pay-tab.active {
              background: var(--gold-soft);
              border-color: rgba(245, 185, 66, 0.55);
              color: var(--gold);
            }
            .cash-note {
              margin-top: 8px;
              padding: 10px 12px;
              border-radius: 10px;
              background: rgba(34, 197, 94, 0.1);
              border: 1px solid rgba(34, 197, 94, 0.28);
              color: #bbf7d0;
              font-size: 12.5px;
              display: none;
            }
            .link-btn {
              background: none;
              border: 0;
              color: var(--gold);
              font-family: var(--font);
              font-size: 12px;
              font-weight: 600;
              cursor: pointer;
              padding: 2px 4px;
            }
            .link-btn:hover { text-decoration: underline; }

            /* ===== TABLES & BADGES ===== */
            .table-wrap { overflow-x: auto; -webkit-overflow-scrolling: touch; }
            table { width: 100%; border-collapse: collapse; min-width: 620px; }
            th {
              text-align: left;
              padding: 11px 12px;
              font-size: 11.5px;
              font-weight: 700;
              letter-spacing: 0.08em;
              text-transform: uppercase;
              color: var(--muted);
              border-bottom: 1px solid var(--border-strong);
            }
            td {
              padding: 13px 12px;
              border-bottom: 1px solid var(--border);
              font-size: 13.5px;
              color: var(--ink-soft);
              vertical-align: middle;
            }
            tbody tr { transition: background 0.14s ease; }
            tbody tr:hover { background: rgba(255, 255, 255, 0.03); }
            tbody tr:last-child td { border-bottom: 0; }
            td strong.primary { color: var(--ink); font-weight: 600; }
            .actions-cell { display: flex; gap: 6px; align-items: center; flex-wrap: nowrap; }
            .empty-state {
              padding: 40px 20px;
              text-align: center;
              color: var(--muted);
            }
            .empty-state svg { opacity: 0.45; margin-bottom: 10px; }
            .empty-state h3 { color: var(--ink); font-size: 17px; margin-bottom: 6px; }

            /* ===== ADMIN STATS & CHARTS ===== */
            .kpi-grid {
              display: grid;
              grid-template-columns: repeat(auto-fit, minmax(215px, 1fr));
              gap: 16px;
              margin-bottom: 20px;
            }
            .kpi-card {
              position: relative;
              overflow: hidden;
              background: var(--glass);
              border: 1px solid var(--border);
              border-radius: 18px;
              padding: 20px;
              box-shadow: var(--shadow-sm);
              transition: transform 0.2s ease, border-color 0.2s ease;
            }
            .kpi-card:hover { transform: translateY(-2px); border-color: var(--border-strong); }
            .kpi-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
            .kpi-label { font-size: 12.5px; font-weight: 600; color: var(--muted); }
            .kpi-icon {
              width: 36px; height: 36px; border-radius: 11px;
              display: grid; place-items: center;
            }
            .kpi-icon.gold { background: var(--gold-soft); color: var(--gold); }
            .kpi-icon.red { background: var(--red-soft); color: var(--red-hi); }
            .kpi-icon.green { background: var(--green-soft); color: var(--green); }
            .kpi-icon.blue { background: var(--blue-soft); color: var(--blue); }
            .kpi-value {
              font-family: var(--display);
              font-size: clamp(24px, 2.6vw, 30px);
              font-weight: 700;
              color: #fff;
              line-height: 1.1;
            }
            .kpi-sub { margin-top: 6px; font-size: 12px; color: var(--muted); }

            .split-grid {
              display: grid;
              grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
              gap: 18px;
              margin-bottom: 18px;
            }
            .bar-item { margin: 13px 0; }
            .bar-meta {
              display: flex;
              justify-content: space-between;
              font-size: 13px;
              margin-bottom: 6px;
              color: var(--ink-soft);
            }
            .bar-track {
              height: 8px;
              border-radius: 999px;
              background: rgba(255, 255, 255, 0.08);
              overflow: hidden;
            }
            .bar-fill {
              height: 100%;
              border-radius: 999px;
              transition: width 0.5s ease;
            }
            .bar-fill.card-fill { background: linear-gradient(90deg, #60a5fa, #3b82f6); }
            .bar-fill.upi-fill { background: linear-gradient(90deg, #f5b942, #e50914); }
            .bar-fill.cash-fill { background: linear-gradient(90deg, #34d399, #10b981); }

            .mini-shows { display: flex; flex-wrap: wrap; gap: 6px; }
            .mini-show {
              display: inline-flex;
              align-items: center;
              gap: 6px;
              padding: 4px 9px;
              border-radius: 8px;
              font-size: 11.5px;
              background: rgba(255, 255, 255, 0.05);
              border: 1px solid var(--border);
              color: var(--ink-soft);
            }
            .mini-show b { color: var(--gold); font-weight: 600; }

            /* ===== MYSURU THEATRES ===== */
            .theatre-section { margin: 38px 0 12px; scroll-margin-top: 88px; }
            .theatre-grid {
              display: grid;
              grid-template-columns: repeat(auto-fit, minmax(245px, 1fr));
              gap: 14px;
            }
            .venue-card { padding: 18px; }
            .venue-heading { display: flex; align-items: center; gap: 12px; }
            .venue-heading h3 { margin: 0; font-size: 15px; }
            .venue-heading .muted { font-size: 12px; }
            .venue-icon {
              display: grid;
              place-items: center;
              width: 38px;
              height: 38px;
              flex: 0 0 38px;
              border-radius: 12px;
              color: var(--gold);
              background: rgba(245, 185, 66, 0.1);
            }
            .venue-movies { list-style: none; padding: 0; margin: 14px 0 0; }
            .venue-movies li { border-top: 1px solid var(--border); }
            .venue-movies li a {
              display: flex;
              align-items: center;
              justify-content: space-between;
              gap: 10px;
              padding: 10px 0;
              color: var(--ink);
              text-decoration: none;
            }
            .venue-movies li a:hover span { color: var(--gold); }
            .venue-movies li span { font-size: 12.5px; font-weight: 600; }
            .venue-movies li small { color: var(--muted); font-size: 11px; text-align: right; white-space: nowrap; }
            .venue-movies .venue-empty { padding-top: 12px; border-top: 1px solid var(--border); font-size: 12px; }

            /* ===== DIGITAL TICKET / RECEIPT ===== */
            .ticket-page { max-width: 780px; margin: 0 auto; }
            .ticket-shell {
              position: relative;
              display: grid;
              grid-template-columns: 1fr 260px;
              border-radius: 24px;
              overflow: hidden;
              background: linear-gradient(155deg, rgba(25, 25, 38, 0.94), rgba(14, 14, 22, 0.97));
              border: 1px solid rgba(255, 255, 255, 0.12);
              box-shadow: 0 32px 80px rgba(0, 0, 0, 0.62);
              animation: fadeUp 0.4s ease-out both;
            }
            .ticket-shell.just-booked {
              border-color: rgba(245, 185, 66, 0.45);
              box-shadow: 0 32px 85px rgba(0, 0, 0, 0.65), 0 0 42px rgba(245, 185, 66, 0.14);
            }
            .ticket-main {
              padding: 28px 30px;
              position: relative;
              background: radial-gradient(circle at 12% 0%, rgba(229, 9, 20, 0.16), transparent 55%);
            }
            .ticket-stub {
              position: relative;
              padding: 28px 24px;
              background: linear-gradient(180deg, rgba(245, 185, 66, 0.08), rgba(0, 0, 0, 0.34));
              border-left: 2px dashed rgba(255, 255, 255, 0.18);
              display: flex;
              flex-direction: column;
              justify-content: space-between;
              gap: 18px;
            }
            .ticket-stub::before, .ticket-stub::after {
              content: '';
              position: absolute;
              left: -13px;
              width: 24px;
              height: 24px;
              border-radius: 50%;
              background: var(--bg);
              border: 1px solid rgba(255, 255, 255, 0.12);
            }
            .ticket-stub::before { top: -13px; }
            .ticket-stub::after { bottom: -13px; }

            .ticket-brand-row {
              display: flex;
              align-items: center;
              justify-content: space-between;
              gap: 10px;
              flex-wrap: wrap;
              margin-bottom: 22px;
            }
            .ticket-title {
              font-family: var(--display);
              font-size: clamp(24px, 3.2vw, 34px);
              font-weight: 700;
              color: #fff;
              margin-bottom: 4px;
            }
            .ticket-meta-grid {
              display: grid;
              grid-template-columns: repeat(2, minmax(0, 1fr));
              gap: 16px 20px;
              margin: 22px 0;
              padding: 18px 0;
              border-top: 1px solid var(--border);
              border-bottom: 1px solid var(--border);
            }
            .tm-item label {
              display: block;
              font-size: 10.5px;
              font-weight: 700;
              letter-spacing: 0.12em;
              text-transform: uppercase;
              color: var(--muted);
              margin-bottom: 4px;
            }
            .tm-item strong { font-size: 15px; color: var(--ink); font-weight: 600; }

            .stub-id {
              font-family: var(--mono);
              font-size: 20px;
              font-weight: 700;
              color: var(--gold);
              letter-spacing: 0.04em;
            }
            .receipt-lines { font-size: 13px; }
            .receipt-line {
              display: flex;
              justify-content: space-between;
              padding: 4px 0;
              color: var(--ink-soft);
            }
            .receipt-line.total {
              margin-top: 6px;
              padding-top: 8px;
              border-top: 1px solid var(--border-strong);
              font-family: var(--display);
              font-size: 16px;
              font-weight: 700;
              color: var(--gold);
            }
            .barcode-box {
              background: #fff;
              padding: 10px 12px 8px;
              border-radius: 10px;
              text-align: center;
            }
            .barcode-bars {
              display: flex;
              align-items: stretch;
              justify-content: space-between;
              height: 44px;
              gap: 1.5px;
            }
            .barcode-bars i {
              display: block;
              background: #111;
              flex: 1;
            }
            .barcode-bars i.w2 { flex: 2; }
            .barcode-bars i.w3 { flex: 3; }
            .barcode-bars i.sp { background: transparent; }
            .barcode-code {
              margin-top: 5px;
              font-family: var(--mono);
              font-size: 10px;
              font-weight: 700;
              letter-spacing: 0.16em;
              color: #222;
            }
            .ticket-actions {
              display: flex;
              align-items: center;
              justify-content: center;
              gap: 12px;
              flex-wrap: wrap;
              margin-top: 22px;
            }

            /* ===== TOASTS ===== */
            .toast-stack {
              position: fixed;
              top: 76px;
              right: 20px;
              z-index: 120;
              display: flex;
              flex-direction: column;
              gap: 10px;
              width: min(370px, calc(100vw - 28px));
              pointer-events: none;
            }
            .toast {
              pointer-events: auto;
              position: relative;
              overflow: hidden;
              display: flex;
              align-items: flex-start;
              gap: 12px;
              padding: 14px 16px;
              border-radius: 14px;
              background: rgba(18, 18, 28, 0.94);
              backdrop-filter: blur(18px);
              border: 1px solid var(--border-strong);
              box-shadow: 0 18px 42px rgba(0, 0, 0, 0.52);
              color: var(--ink);
              font-size: 13.5px;
              animation: toastIn 0.28s cubic-bezier(0.2, 0.8, 0.2, 1) both;
            }
            .toast.leaving { animation: toastOut 0.22s ease-in both; }
            .toast-icon {
              width: 26px; height: 26px; border-radius: 8px;
              display: grid; place-items: center; flex-shrink: 0; font-weight: 800; font-size: 13px;
            }
            .toast.ok { border-color: rgba(34, 197, 94, 0.42); }
            .toast.ok .toast-icon { background: var(--green-soft); color: var(--green); }
            .toast.err { border-color: rgba(239, 68, 68, 0.45); }
            .toast.err .toast-icon { background: var(--red-soft); color: #f87171; }
            .toast.warn { border-color: rgba(245, 185, 66, 0.45); }
            .toast.warn .toast-icon { background: var(--gold-soft); color: var(--gold); }
            .toast-body { flex: 1; padding-top: 2px; line-height: 1.4; }
            .toast-close {
              background: none; border: 0; color: var(--muted); cursor: pointer;
              font-size: 18px; line-height: 1; padding: 0 2px;
            }
            .toast-close:hover { color: #fff; }
            .toast-bar {
              position: absolute; left: 0; bottom: 0; height: 3px; width: 100%;
              transform-origin: left;
              animation: progressShrink 4.6s linear forwards;
            }
            .toast.ok .toast-bar { background: var(--green); }
            .toast.err .toast-bar { background: #ef4444; }
            .toast.warn .toast-bar { background: var(--gold); }

            /* ===== MODALS ===== */
            .modal-backdrop {
              position: fixed;
              inset: 0;
              z-index: 110;
              background: rgba(5, 5, 10, 0.72);
              backdrop-filter: blur(8px);
              display: none;
              align-items: center;
              justify-content: center;
              padding: 18px;
            }
            .modal-backdrop.open { display: flex; }
            .modal-card {
              width: 100%;
              max-width: 460px;
              background: rgba(20, 20, 32, 0.96);
              border: 1px solid rgba(255, 255, 255, 0.14);
              border-radius: 22px;
              padding: 26px;
              box-shadow: 0 32px 80px rgba(0, 0, 0, 0.72);
              animation: modalIn 0.22s cubic-bezier(0.2, 0.8, 0.2, 1) both;
            }
            .modal-head {
              display: flex;
              align-items: flex-start;
              justify-content: space-between;
              gap: 12px;
              margin-bottom: 14px;
            }
            .modal-head h3 { font-size: 20px; color: #fff; }
            .modal-close {
              background: rgba(255, 255, 255, 0.06);
              border: 1px solid var(--border);
              color: var(--ink-soft);
              width: 32px; height: 32px;
              border-radius: 9px;
              cursor: pointer;
              font-size: 18px;
              display: grid; place-items: center;
            }
            .modal-close:hover { background: rgba(255, 255, 255, 0.12); color: #fff; }
            .modal-summary {
              margin: 14px 0 18px;
              padding: 14px;
              border-radius: 14px;
              background: rgba(0, 0, 0, 0.34);
              border: 1px solid var(--border);
              font-size: 13.5px;
            }
            .modal-kv {
              display: flex;
              justify-content: space-between;
              gap: 12px;
              padding: 5px 0;
              color: var(--ink-soft);
            }
            .modal-kv strong { color: var(--ink); text-align: right; }
            .modal-kv.grand {
              margin-top: 8px;
              padding-top: 10px;
              border-top: 1px solid var(--border-strong);
              font-family: var(--display);
              font-size: 16px;
              color: var(--ink);
            }
            .modal-kv.grand strong { color: var(--gold); font-size: 20px; }
            .modal-actions {
              display: flex;
              justify-content: flex-end;
              gap: 10px;
              flex-wrap: wrap;
              margin-top: 18px;
            }

            /* Spinner */
            .spinner {
              width: 15px; height: 15px;
              border: 2px solid rgba(255,255,255,0.35);
              border-top-color: #fff;
              border-radius: 50%;
              animation: spin 0.7s linear infinite;
              display: inline-block;
            }

            /* Footer */
            footer.site-foot {
              position: relative;
              z-index: 1;
              text-align: center;
              padding: 18px 20px 30px;
              font-size: 12.5px;
              color: #676780;
            }

            /* ===== ANIMATIONS ===== */
            @keyframes fadeUp {
              from { opacity: 0; transform: translateY(10px); }
              to { opacity: 1; transform: translateY(0); }
            }
            @keyframes seatPop {
              0% { transform: scale(0.92); }
              55% { transform: scale(1.1); }
              100% { transform: scale(1); }
            }
            @keyframes toastIn {
              from { opacity: 0; transform: translateX(24px) scale(0.96); }
              to { opacity: 1; transform: translateX(0) scale(1); }
            }
            @keyframes toastOut {
              to { opacity: 0; transform: translateX(24px) scale(0.96); }
            }
            @keyframes modalIn {
              from { opacity: 0; transform: translateY(12px) scale(0.96); }
              to { opacity: 1; transform: translateY(0) scale(1); }
            }
            @keyframes progressShrink {
              from { transform: scaleX(1); }
              to { transform: scaleX(0); }
            }
            @keyframes pulse {
              0%, 100% { opacity: 1; }
              50% { opacity: 0.45; }
            }
            @keyframes shimmerBeam {
              0%, 100% { opacity: 0.75; }
              50% { opacity: 1; }
            }
            @keyframes spin { to { transform: rotate(360deg); } }

            /* ===== RESPONSIVE ===== */
            @media (max-width: 920px) {
              .booking-layout { grid-template-columns: 1fr; }
              .summary-card { position: static; }
            }
            @media (max-width: 720px) {
              .ticket-shell { grid-template-columns: 1fr; }
              .ticket-stub {
                border-left: 0;
                border-top: 2px dashed rgba(255, 255, 255, 0.2);
              }
              .ticket-stub::before { left: -13px; top: -13px; }
              .ticket-stub::after { left: auto; right: -13px; top: -13px; bottom: auto; }
              .nav-user { padding-left: 0; border-left: 0; margin-left: auto; }
            }
            @media (max-width: 560px) {
              main.container { padding: 18px 14px 48px; }
              .hero { padding: 22px 18px; }
              .auth-card { padding: 26px 20px; }
              .ticket-main, .ticket-stub { padding: 22px 18px; }
              .toast-stack {
                top: auto;
                bottom: 16px;
                right: 14px;
                left: 14px;
                width: auto;
              }
              .user-pill .uname { display: none; }
              .movie-grid { grid-template-columns: 1fr; }
            }

            /* ===== PRINT RECEIPT ===== */
            @media print {
              body { background: #fff !important; color: #111 !important; }
              body::before, .nav-wrap, .site-foot, .toast-stack, .ticket-actions, .back-link, .modal-backdrop {
                display: none !important;
              }
              main.container { padding: 0 !important; max-width: 100% !important; }
              .ticket-page { max-width: 720px !important; margin: 16px auto !important; }
              .ticket-shell {
                background: #fff !important;
                color: #111 !important;
                border: 2px solid #222 !important;
                box-shadow: none !important;
                grid-template-columns: 1fr 240px !important;
              }
              .ticket-main { background: #fff !important; }
              .ticket-stub {
                background: #f8f8fa !important;
                border-left: 2px dashed #555 !important;
              }
              .ticket-stub::before, .ticket-stub::after {
                background: #fff !important;
                border-color: #222 !important;
              }
              .ticket-title, .tm-item strong, .stub-id, .receipt-line, .receipt-line.total, .brand {
                color: #111 !important;
                text-shadow: none !important;
              }
              .brand-accent { color: #b91c1c !important; }
              .badge, .chip, .chip.gold {
                background: #f3f4f6 !important;
                color: #111 !important;
                border-color: #666 !important;
              }
              .muted, .tm-item label, .soft { color: #444 !important; }
              .barcode-box { border: 1px solid #ccc; }
              * { -webkit-print-color-adjust: exact !important; print-color-adjust: exact !important; }
            }

            @media (prefers-reduced-motion: reduce) {
              *, *::before, *::after {
                animation-duration: 0.01ms !important;
                transition-duration: 0.01ms !important;
                scroll-behavior: auto !important;
              }
            }
            """;

    static final String JS = """
            (function () {
              'use strict';

              function money(v) {
                var n = Math.round((Number(v) || 0) * 100) / 100;
                var fixed = Math.abs(n - Math.round(n)) < 0.001 ? Math.round(n).toLocaleString('en-IN')
                  : n.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
                return '₹' + fixed;
              }

              function round2(v) {
                return Math.round(v * 100) / 100;
              }

              function escHtml(s) {
                return String(s == null ? '' : s)
                  .replace(/&/g, '&amp;').replace(/</g, '&lt;')
                  .replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
              }

              /* ===== TOASTS ===== */
              var toastStack = null;
              function ensureToastStack() {
                if (!toastStack) {
                  toastStack = document.createElement('div');
                  toastStack.className = 'toast-stack';
                  toastStack.setAttribute('aria-live', 'polite');
                  document.body.appendChild(toastStack);
                }
                return toastStack;
              }

              window.cbToast = function (msg, type, duration) {
                if (!msg) return;
                var kind = type === 'err' ? 'err' : (type === 'warn' ? 'warn' : 'ok');
                var icon = kind === 'ok' ? '✓' : (kind === 'warn' ? '!' : '✕');
                var ms = duration || 4600;
                var stack = ensureToastStack();
                var el = document.createElement('div');
                el.className = 'toast ' + kind;
                el.setAttribute('role', kind === 'err' ? 'alert' : 'status');
                el.innerHTML =
                  '<div class="toast-icon">' + icon + '</div>' +
                  '<div class="toast-body">' + escHtml(msg) + '</div>' +
                  '<button type="button" class="toast-close" aria-label="Dismiss">&times;</button>' +
                  '<div class="toast-bar" style="animation-duration:' + ms + 'ms"></div>';
                stack.appendChild(el);

                var gone = false;
                function close() {
                  if (gone) return;
                  gone = true;
                  el.classList.add('leaving');
                  setTimeout(function () { if (el.parentNode) el.parentNode.removeChild(el); }, 230);
                }
                el.querySelector('.toast-close').addEventListener('click', close);
                setTimeout(close, ms);
              };

              // Auto-show flash message from server and strip t/m query params
              var flashEl = document.getElementById('cb-flash-data');
              if (flashEl) {
                var fm = flashEl.getAttribute('data-msg');
                var ft = flashEl.getAttribute('data-type');
                if (fm) window.cbToast(fm, ft || 'ok');
                try {
                  var url = new URL(window.location.href);
                  if (url.searchParams.has('m') || url.searchParams.has('t')) {
                    url.searchParams.delete('m');
                    url.searchParams.delete('t');
                    window.history.replaceState({}, '', url.pathname + url.search + url.hash);
                  }
                } catch (_) {}
              }

              /* ===== CONFIRMATION MODAL ===== */
              var modalBackdrop = null;
              function ensureModal() {
                if (!modalBackdrop) {
                  modalBackdrop = document.createElement('div');
                  modalBackdrop.className = 'modal-backdrop';
                  modalBackdrop.id = 'cb-modal';
                  modalBackdrop.setAttribute('role', 'dialog');
                  modalBackdrop.setAttribute('aria-modal', 'true');
                  document.body.appendChild(modalBackdrop);
                  modalBackdrop.addEventListener('click', function (e) {
                    if (e.target === modalBackdrop) closeModal();
                  });
                  document.addEventListener('keydown', function (e) {
                    if (e.key === 'Escape' && modalBackdrop.classList.contains('open')) closeModal();
                  });
                }
                return modalBackdrop;
              }

              function closeModal() {
                if (!modalBackdrop) return;
                modalBackdrop.classList.remove('open');
                document.body.style.overflow = '';
              }

              window.cbConfirm = function (opts) {
                var mb = ensureModal();
                var btnCls = opts.danger ? 'btn danger' : (opts.gold ? 'btn gold' : 'btn');
                mb.innerHTML =
                  '<div class="modal-card">' +
                    '<div class="modal-head">' +
                      '<h3>' + escHtml(opts.title || 'Confirm action') + '</h3>' +
                      '<button type="button" class="modal-close" aria-label="Close">&times;</button>' +
                    '</div>' +
                    (opts.message ? '<p class="soft" style="margin:0 0 12px;font-size:14px">' + escHtml(opts.message) + '</p>' : '') +
                    (opts.bodyHtml || '') +
                    '<div class="modal-actions">' +
                      '<button type="button" class="btn alt" data-act="cancel">' + escHtml(opts.cancelText || 'Cancel') + '</button>' +
                      '<button type="button" class="' + btnCls + '" data-act="confirm">' + escHtml(opts.confirmText || 'Confirm') + '</button>' +
                    '</div>' +
                  '</div>';
                mb.classList.add('open');
                document.body.style.overflow = 'hidden';
                var cancelBtn = mb.querySelector('[data-act="cancel"]');
                var confirmBtn = mb.querySelector('[data-act="confirm"]');
                mb.querySelector('.modal-close').addEventListener('click', closeModal);
                cancelBtn.addEventListener('click', closeModal);
                confirmBtn.addEventListener('click', function () {
                  if (opts.loadingText) {
                    confirmBtn.disabled = true;
                    confirmBtn.innerHTML = '<span class="spinner"></span> ' + escHtml(opts.loadingText);
                  } else {
                    closeModal();
                  }
                  if (typeof opts.onConfirm === 'function') opts.onConfirm();
                });
                confirmBtn.focus();
              };

              // Intercept declarative confirmation forms (replaces native confirm())
              document.addEventListener('submit', function (e) {
                var form = e.target;
                if (!form || !form.getAttribute) return;
                var msg = form.getAttribute('data-confirm');
                if (!msg || form.dataset.confirmed === '1') return;
                e.preventDefault();
                window.cbConfirm({
                  title: form.getAttribute('data-confirm-title') || 'Are you sure?',
                  message: msg,
                  confirmText: form.getAttribute('data-confirm-btn') || 'Confirm',
                  danger: form.getAttribute('data-confirm-danger') === '1',
                  onConfirm: function () {
                    form.dataset.confirmed = '1';
                    form.submit();
                  }
                });
              });

              /* ===== PASSWORD TOGGLE & DEMO FILL ===== */
              document.querySelectorAll('.pw-toggle').forEach(function (btn) {
                btn.addEventListener('click', function () {
                  var inp = btn.parentElement.querySelector('input');
                  if (!inp) return;
                  var show = inp.type === 'password';
                  inp.type = show ? 'text' : 'password';
                  btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
                  btn.style.color = show ? 'var(--gold)' : '';
                });
              });

              var demoFill = document.getElementById('fill-demo-admin');
              if (demoFill) {
                demoFill.addEventListener('click', function () {
                  var u = document.querySelector('input[name="username"]');
                  var p = document.querySelector('input[name="password"]');
                  if (u && p) {
                    u.value = 'admin';
                    p.value = 'admin123';
                    window.cbToast('Demo admin credentials filled.', 'ok', 2800);
                  }
                });
              }

              /* ===== MOVIES SEARCH & GENRE FILTER ===== */
              var movieSearch = document.getElementById('movie-search');
              var movieCards = Array.prototype.slice.call(document.querySelectorAll('.movie-card'));
              var filterPills = Array.prototype.slice.call(document.querySelectorAll('.filter-pill[data-genre]'));
              if (movieCards.length) {
                var activeGenre = 'all';
                function filterMovies() {
                  var q = movieSearch ? movieSearch.value.trim().toLowerCase() : '';
                  var shown = 0;
                  movieCards.forEach(function (card) {
                    var title = (card.getAttribute('data-title') || '').toLowerCase();
                    var genre = (card.getAttribute('data-genre') || '').toLowerCase();
                    var ok = (activeGenre === 'all' || genre === activeGenre) && (!q || title.indexOf(q) !== -1 || genre.indexOf(q) !== -1);
                    card.style.display = ok ? '' : 'none';
                    if (ok) shown++;
                  });
                  var empty = document.getElementById('movies-empty-filter');
                  if (empty) empty.style.display = shown === 0 ? 'block' : 'none';
                }
                if (movieSearch) movieSearch.addEventListener('input', filterMovies);
                filterPills.forEach(function (pill) {
                  pill.addEventListener('click', function () {
                    activeGenre = (pill.getAttribute('data-genre') || 'all').toLowerCase();
                    filterPills.forEach(function (p) { p.classList.toggle('active', p === pill); });
                    filterMovies();
                  });
                });
              }

              /* ===== SEAT MAP & LIVE GST CALCULATOR ===== */
              var bookForm = document.getElementById('book-form');
              if (bookForm) {
                var price = Number(bookForm.getAttribute('data-price')) || 0;
                var gstRate = Number(bookForm.getAttribute('data-gst-rate')) || 0.18;
                var movieTitle = bookForm.getAttribute('data-movie') || '';
                var showTime = bookForm.getAttribute('data-time') || '';
                var seats = Array.prototype.slice.call(bookForm.querySelectorAll('input[name="seat"]'));
                var chipsEl = document.getElementById('selected-chips');
                var countEl = document.getElementById('seat-count');
                var availEl = document.getElementById('avail-count');
                var subEl = document.getElementById('calc-subtotal');
                var gstEl = document.getElementById('calc-gst');
                var totEl = document.getElementById('calc-total');
                var clearBtn = document.getElementById('clear-seats');
                var payBtn = document.getElementById('pay-btn');
                var modeInput = document.getElementById('mode');
                var detailWrap = document.getElementById('detail-wrap');
                var detailLabel = document.getElementById('detail-label');
                var detailInput = document.getElementById('detail');
                var cashNote = document.getElementById('cash-note');
                var payTabs = Array.prototype.slice.call(document.querySelectorAll('.pay-tab'));
                var totalSeats = seats.length;
                var bookedCount = seats.filter(function (s) { return s.disabled; }).length;

                // Tooltip element
                var tt = document.createElement('div');
                tt.className = 'seat-tooltip';
                document.body.appendChild(tt);

                function selectedSeats() {
                  return seats.filter(function (s) { return s.checked; })
                    .map(function (s) { return s.value; })
                    .sort(function (a, b) {
                      return a.charCodeAt(0) - b.charCodeAt(0) || Number(a.slice(1)) - Number(b.slice(1));
                    });
                }

                function updateSummary() {
                  var sel = selectedSeats();
                  var n = sel.length;
                  var subtotal = round2(n * price);
                  var gst = round2(subtotal * gstRate);
                  var grand = round2(subtotal + gst);

                  if (countEl) countEl.textContent = n + ' / 10 selected';
                  if (availEl) availEl.textContent = (totalSeats - bookedCount - n) + ' of ' + totalSeats + ' available';
                  if (subEl) subEl.textContent = n + ' × ' + money(price) + '  (' + money(subtotal) + ')';
                  if (gstEl) gstEl.textContent = money(gst);
                  if (totEl) totEl.textContent = money(grand);
                  if (clearBtn) clearBtn.style.display = n > 0 ? 'inline-block' : 'none';
                  if (payBtn) payBtn.textContent = n > 0 ? 'Review & Pay ' + money(grand) : 'Select seats to continue';

                  if (chipsEl) {
                    if (n === 0) {
                      chipsEl.innerHTML = '<span class="chip-empty">Tap green seats on the map to begin</span>';
                    } else {
                      chipsEl.innerHTML = sel.map(function (id) {
                        return '<button type="button" class="chip gold removable" data-unseat="' + escHtml(id) + '" title="Remove ' + escHtml(id) + '">' + escHtml(id) + ' &times;</button>';
                      }).join('');
                      chipsEl.querySelectorAll('[data-unseat]').forEach(function (c) {
                        c.addEventListener('click', function () {
                          var target = bookForm.querySelector('input[name="seat"][value="' + c.getAttribute('data-unseat') + '"]');
                          if (target) { target.checked = false; updateSummary(); }
                        });
                      });
                    }
                  }
                }

                function showTooltip(label) {
                  var inp = label.querySelector('input');
                  if (!inp) return;
                  var rect = label.getBoundingClientRect();
                  var status = inp.disabled ? 'booked' : (inp.checked ? 'sel' : 'avail');
                  var statusText = inp.disabled ? 'Booked' : (inp.checked ? 'Selected' : 'Available');
                  var sub = inp.disabled ? 'Unavailable for this show' : (inp.checked ? money(price) + ' + GST • Click to remove' : money(price) + ' + 18% GST • Click to select');
                  tt.innerHTML = '<strong>Seat ' + escHtml(inp.value) + '</strong><span class="tt-status ' + status + '">' + statusText + '</span><span class="tt-sub">' + escHtml(sub) + '</span>';
                  tt.style.left = (rect.left + rect.width / 2) + 'px';
                  tt.style.top = rect.top + 'px';
                  tt.classList.add('show');
                }

                function hideTooltip() { tt.classList.remove('show'); }

                seats.forEach(function (s) {
                  s.addEventListener('change', function () {
                    var sel = selectedSeats();
                    if (sel.length > 10) {
                      s.checked = false;
                      window.cbToast('Maximum 10 seats allowed per booking.', 'warn', 3600);
                    }
                    updateSummary();
                    if (s.parentElement) showTooltip(s.parentElement);
                  });
                  var lbl = s.parentElement;
                  if (lbl) {
                    lbl.addEventListener('mouseenter', function () { showTooltip(lbl); });
                    lbl.addEventListener('mouseleave', hideTooltip);
                    lbl.addEventListener('focusin', function () { showTooltip(lbl); });
                    lbl.addEventListener('focusout', hideTooltip);
                  }
                });
                window.addEventListener('scroll', hideTooltip, { passive: true });

                if (clearBtn) {
                  clearBtn.addEventListener('click', function () {
                    seats.forEach(function (s) { s.checked = false; });
                    updateSummary();
                    window.cbToast('Seat selection cleared.', 'ok', 2200);
                  });
                }

                function setPaymentMode(mode) {
                  if (modeInput) modeInput.value = mode;
                  payTabs.forEach(function (t) {
                    t.classList.toggle('active', t.getAttribute('data-mode') === mode);
                  });
                  if (mode === 'Cash') {
                    if (detailWrap) detailWrap.style.display = 'none';
                    if (detailInput) { detailInput.disabled = true; detailInput.required = false; }
                    if (cashNote) cashNote.style.display = 'block';
                  } else if (mode === 'UPI') {
                    if (detailWrap) detailWrap.style.display = 'block';
                    if (cashNote) cashNote.style.display = 'none';
                    if (detailLabel) detailLabel.textContent = 'UPI ID';
                    if (detailInput) {
                      detailInput.disabled = false;
                      detailInput.placeholder = 'yourname@bank';
                      detailInput.maxLength = 64;
                    }
                  } else {
                    if (detailWrap) detailWrap.style.display = 'block';
                    if (cashNote) cashNote.style.display = 'none';
                    if (detailLabel) detailLabel.textContent = 'Card number (16 digits)';
                    if (detailInput) {
                      detailInput.disabled = false;
                      detailInput.placeholder = '1234 5678 9012 3456';
                      detailInput.maxLength = 19;
                    }
                  }
                }

                payTabs.forEach(function (tab) {
                  tab.addEventListener('click', function () {
                    setPaymentMode(tab.getAttribute('data-mode') || 'Card');
                    if (detailInput && !detailInput.disabled) detailInput.focus();
                  });
                });

                if (detailInput) {
                  detailInput.addEventListener('input', function () {
                    if (modeInput && modeInput.value === 'Card') {
                      var digits = detailInput.value.replace(/\\D/g, '').slice(0, 16);
                      detailInput.value = digits.replace(/(\\d{4})(?=\\d)/g, '$1 ');
                    }
                  });
                }

                setPaymentMode(modeInput ? modeInput.value : 'Card');
                updateSummary();

                bookForm.addEventListener('submit', function (e) {
                  if (bookForm.dataset.confirmed === '1') return;
                  e.preventDefault();
                  var sel = selectedSeats();
                  if (sel.length === 0) {
                    window.cbToast('Please select at least one seat before continuing.', 'warn');
                    return;
                  }
                  var mode = modeInput ? modeInput.value : 'Card';
                  var rawDetail = detailInput ? detailInput.value.trim() : '';
                  var cleanDetail = mode === 'Card' ? rawDetail.replace(/[\\s-]+/g, '') : rawDetail;

                  if (mode === 'Card' && !/^\\d{16}$/.test(cleanDetail)) {
                    window.cbToast('Enter a valid 16-digit card number.', 'err');
                    if (detailInput) detailInput.focus();
                    return;
                  }
                  if (mode === 'UPI' && !/^[\\w.\\-]+@\\w+$/.test(cleanDetail)) {
                    window.cbToast('Enter a valid UPI ID like name@bank.', 'err');
                    if (detailInput) detailInput.focus();
                    return;
                  }

                  var subtotal = round2(sel.length * price);
                  var gst = round2(subtotal * gstRate);
                  var grand = round2(subtotal + gst);
                  var maskedPay = mode === 'Card' ? 'Card (•••• ' + cleanDetail.slice(-4) + ')'
                    : (mode === 'UPI' ? 'UPI (' + cleanDetail + ')' : 'Cash at counter');

                  var html =
                    '<div class="modal-summary">' +
                      '<div class="modal-kv"><span>Movie</span><strong>' + escHtml(movieTitle) + '</strong></div>' +
                      '<div class="modal-kv"><span>Showtime</span><strong>' + escHtml(showTime) + '</strong></div>' +
                      '<div class="modal-kv"><span>Seats (' + sel.length + ')</span><strong class="mono" style="color:var(--gold)">' + escHtml(sel.join(', ')) + '</strong></div>' +
                      '<div class="modal-kv"><span>Payment</span><strong>' + escHtml(maskedPay) + '</strong></div>' +
                      '<div class="modal-kv" style="margin-top:6px;padding-top:8px;border-top:1px solid var(--border)"><span>Ticket Subtotal</span><strong class="num">' + money(subtotal) + '</strong></div>' +
                      '<div class="modal-kv"><span>GST (18%)</span><strong class="num">' + money(gst) + '</strong></div>' +
                      '<div class="modal-kv grand"><span>Total Payable</span><strong class="num">' + money(grand) + '</strong></div>' +
                    '</div>';

                  window.cbConfirm({
                    title: 'Confirm Your Booking',
                    message: 'Review your seats and GST-inclusive total before finalizing.',
                    bodyHtml: html,
                    confirmText: 'Confirm & Pay ' + money(grand),
                    cancelText: 'Go Back',
                    loadingText: 'Confirming...',
                    gold: true,
                    onConfirm: function () {
                      if (mode === 'Card' && detailInput) detailInput.value = cleanDetail;
                      bookForm.dataset.confirmed = '1';
                      bookForm.submit();
                    }
                  });
                });
              }

              /* ===== DIGITAL TICKET PRINT & PNG DOWNLOAD ===== */
              var printBtn = document.getElementById('print-ticket-btn');
              if (printBtn) {
                printBtn.addEventListener('click', function () {
                  window.print();
                });
              }

              var dlBtn = document.getElementById('download-ticket-btn');
              var ticketDataEl = document.getElementById('ticket-data');
              if (dlBtn && ticketDataEl) {
                dlBtn.addEventListener('click', function () {
                  try {
                    var t = JSON.parse(ticketDataEl.textContent);
                    var c = document.createElement('canvas');
                    c.width = 1200;
                    c.height = 600;
                    var ctx = c.getContext('2d');

                    // Background
                    var bg = ctx.createLinearGradient(0, 0, 1200, 600);
                    bg.addColorStop(0, '#13131e');
                    bg.addColorStop(1, '#09090f');
                    ctx.fillStyle = bg;
                    ctx.fillRect(0, 0, 1200, 600);

                    // Ambient glow
                    var glow = ctx.createRadialGradient(140, 80, 20, 140, 80, 380);
                    glow.addColorStop(0, 'rgba(229,9,20,0.28)');
                    glow.addColorStop(1, 'rgba(229,9,20,0)');
                    ctx.fillStyle = glow;
                    ctx.fillRect(0, 0, 1200, 600);

                    // Outer ticket border
                    ctx.strokeStyle = 'rgba(255,255,255,0.2)';
                    ctx.lineWidth = 2;
                    ctx.strokeRect(24, 24, 1152, 552);

                    // Stub panel
                    ctx.fillStyle = 'rgba(245,185,66,0.08)';
                    ctx.fillRect(820, 24, 356, 552);

                    // Dashed tear line
                    ctx.save();
                    ctx.setLineDash([10, 10]);
                    ctx.strokeStyle = 'rgba(255,255,255,0.3)';
                    ctx.beginPath();
                    ctx.moveTo(820, 44);
                    ctx.lineTo(820, 556);
                    ctx.stroke();
                    ctx.restore();

                    // Notches
                    ctx.fillStyle = '#09090f';
                    ctx.beginPath(); ctx.arc(820, 24, 18, 0, Math.PI * 2); ctx.fill();
                    ctx.beginPath(); ctx.arc(820, 576, 18, 0, Math.PI * 2); ctx.fill();

                    // Brand
                    ctx.fillStyle = '#e50914';
                    ctx.fillRect(62, 62, 42, 42);
                    ctx.fillStyle = '#ffffff';
                    ctx.font = 'bold 24px sans-serif';
                    ctx.fillText('CB', 66, 91);
                    ctx.font = 'bold 26px sans-serif';
                    ctx.fillText('CINE-BOOK', 118, 92);

                    // Status pill
                    ctx.fillStyle = 'rgba(34,197,94,0.2)';
                    ctx.fillRect(620, 65, 152, 34);
                    ctx.fillStyle = '#86efac';
                    ctx.font = 'bold 15px sans-serif';
                    ctx.fillText('CONFIRMED', 647, 87);

                    // Movie title
                    ctx.fillStyle = '#ffffff';
                    ctx.font = 'bold 42px sans-serif';
                    var title = String(t.movie || '').slice(0, 32);
                    ctx.fillText(title, 62, 182);

                    ctx.fillStyle = '#f5b942';
                    ctx.font = 'bold 18px sans-serif';
                    ctx.fillText('DIGITAL MOVIE PASS  •  E-RECEIPT', 62, 218);

                    // Divider
                    ctx.strokeStyle = 'rgba(255,255,255,0.12)';
                    ctx.beginPath(); ctx.moveTo(62, 250); ctx.lineTo(772, 250); ctx.stroke();

                    // Details grid
                    function drawField(label, val, x, y) {
                      ctx.fillStyle = '#8b8ba3';
                      ctx.font = 'bold 13px sans-serif';
                      ctx.fillText(label.toUpperCase(), x, y);
                      ctx.fillStyle = '#f5f5f8';
                      ctx.font = 'bold 22px sans-serif';
                      ctx.fillText(String(val || '').slice(0, 26), x, y + 32);
                    }
                    drawField('Theatre', t.theatre, 62, 294);
                    drawField('Showtime', t.time, 420, 294);
                    drawField('Customer', t.customer, 62, 374);
                    drawField('Booking ID', t.code, 420, 374);
                    drawField('Booked On', t.created, 62, 442);

                    // Seats row
                    ctx.fillStyle = '#8b8ba3';
                    ctx.font = 'bold 13px sans-serif';
                    ctx.fillText('SEATS', 62, 492);
                    var sx = 62;
                    (t.seats || []).forEach(function (s) {
                      ctx.fillStyle = 'rgba(245,185,66,0.18)';
                      ctx.fillRect(sx, 506, 58, 38);
                      ctx.strokeStyle = 'rgba(245,185,66,0.65)';
                      ctx.strokeRect(sx, 506, 58, 38);
                      ctx.fillStyle = '#f5b942';
                      ctx.font = 'bold 18px monospace';
                      ctx.fillText(s, sx + 15, 531);
                      sx += 68;
                    });

                    // Stub content
                    ctx.fillStyle = '#8b8ba3';
                    ctx.font = 'bold 13px sans-serif';
                    ctx.fillText('BOOKING REFERENCE', 858, 86);
                    ctx.fillStyle = '#f5b942';
                    ctx.font = 'bold 30px monospace';
                    ctx.fillText(t.code, 858, 126);

                    ctx.fillStyle = '#8b8ba3';
                    ctx.font = 'bold 13px sans-serif';
                    ctx.fillText('PAYMENT SUMMARY', 858, 186);

                    function drawAmt(lbl, amt, y, gold) {
                      ctx.fillStyle = gold ? '#f5b942' : '#c7c7d6';
                      ctx.font = (gold ? 'bold 20px' : '17px') + ' sans-serif';
                      ctx.fillText(lbl, 858, y);
                      ctx.textAlign = 'right';
                      ctx.fillText(amt, 1138, y);
                      ctx.textAlign = 'left';
                    }
                    drawAmt('Base Fare', t.subtotal, 224, false);
                    drawAmt('GST (18%)', t.gst, 258, false);
                    ctx.strokeStyle = 'rgba(255,255,255,0.2)';
                    ctx.beginPath(); ctx.moveTo(858, 278); ctx.lineTo(1138, 278); ctx.stroke();
                    drawAmt('Total Paid', t.total, 312, true);

                    ctx.fillStyle = '#8b8ba3';
                    ctx.font = '15px sans-serif';
                    ctx.fillText('Paid via ' + t.mode, 858, 350);

                    // White barcode card
                    ctx.fillStyle = '#ffffff';
                    ctx.fillRect(858, 412, 280, 112);
                    var seed = Number(t.id) || 1;
                    var bx = 876;
                    for (var i = 0; i < 42; i++) {
                      var w = ((seed * 17 + i * 31) % 3) + 2;
                      if (i % 2 === 0 || (seed + i) % 5 === 0) {
                        ctx.fillStyle = '#111111';
                        ctx.fillRect(bx, 428, w, 62);
                      }
                      bx += w + 2.2;
                      if (bx > 1118) break;
                    }
                    ctx.fillStyle = '#222222';
                    ctx.font = 'bold 13px monospace';
                    ctx.textAlign = 'center';
                    ctx.fillText(t.code + '  CINEBOOK', 998, 511);
                    ctx.textAlign = 'left';

                    var a = document.createElement('a');
                    a.download = 'CineBook-Ticket-' + t.id + '.png';
                    a.href = c.toDataURL('image/png');
                    document.body.appendChild(a);
                    a.click();
                    document.body.removeChild(a);
                    window.cbToast('Ticket PNG downloaded!', 'ok', 3000);
                  } catch (err) {
                    window.cbToast('Use Print / Save PDF to save your ticket.', 'warn');
                  }
                });
              }

              /* ===== REPORTS SEARCH, FILTER & CSV EXPORT ===== */
              var repSearch = document.getElementById('report-search');
              var repMode = document.getElementById('report-mode');
              var repRows = Array.prototype.slice.call(document.querySelectorAll('tr[data-report-row]'));
              if (repRows.length) {
                function filterReports() {
                  var q = repSearch ? repSearch.value.trim().toLowerCase() : '';
                  var m = repMode ? repMode.value.toLowerCase() : 'all';
                  var count = 0;
                  repRows.forEach(function (tr) {
                    var txt = tr.textContent.toLowerCase();
                    var rm = (tr.getAttribute('data-mode') || '').toLowerCase();
                    var ok = (m === 'all' || rm === m) && (!q || txt.indexOf(q) !== -1);
                    tr.style.display = ok ? '' : 'none';
                    if (ok) count++;
                  });
                  var empty = document.getElementById('report-empty-filter');
                  if (empty) empty.style.display = count === 0 ? '' : 'none';
                }
                if (repSearch) repSearch.addEventListener('input', filterReports);
                if (repMode) repMode.addEventListener('change', filterReports);
              }

              var csvBtn = document.getElementById('export-csv-btn');
              if (csvBtn) {
                csvBtn.addEventListener('click', function () {
                  var table = document.getElementById('reports-table');
                  if (!table) return;
                  function csvCell(s) {
                    var t = String(s || '').replace(/\\s+/g, ' ').trim();
                    if (/^[=+\\-@]/.test(t)) t = "'" + t;
                    return '"' + t.replace(/"/g, '""') + '"';
                  }
                  var lines = [];
                  table.querySelectorAll('tr').forEach(function (tr) {
                    if (tr.style.display === 'none' || tr.id === 'report-empty-filter') return;
                    var cells = Array.prototype.slice.call(tr.querySelectorAll('th,td'));
                    var vals = cells.slice(0, -1).map(function (c) { return csvCell(c.textContent); });
                    if (vals.length) lines.push(vals.join(','));
                  });
                  var blob = new Blob([lines.join('\\n')], { type: 'text/csv;charset=utf-8;' });
                  var url = URL.createObjectURL(blob);
                  var a = document.createElement('a');
                  a.href = url;
                  a.download = 'cinebook-bookings-report.csv';
                  document.body.appendChild(a);
                  a.click();
                  document.body.removeChild(a);
                  URL.revokeObjectURL(url);
                  window.cbToast('Bookings CSV exported.', 'ok', 3000);
                });
              }
            })();
            """;
}

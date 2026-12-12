# TODO

Where Shall We Dance? (this project, formerly dancemoments) and the dance partner search (the
shallwedance.org project) are two applications for two questions — *where* and *who* — that point at each
other. This file records what is left to do on the *where* side and on the seam between the two.

Decisions taken (2026-11-08):

- **The public pages are multilingual (EN/NL/DE), the admin stays English** (revised 2026-12-12, supersedes the
  earlier "English only" decision). The outer application owns the language and passes it as `?lang=`; a `lang`
  cookie is the fallback, and English is the default. Copy lives in `messages.properties`,
  `messages_nl.properties` and `messages_de.properties`; title, subtitle and disclaimer are content and live in
  the `settings_translation` table, editable under `/app/settingstranslation`. The iCal feed, the sitemap, the
  robots file and the admin stay English. Phrase-level UI copy is translated, but event, location and label
  names/descriptions stay in the language their source wrote them (consequence: a Dutch event on a German page).
- **Language belongs to the user, not to the location** (a Dutch dancer visits a German location), so a
  `CalendarLocation` gets no language or country metadata.
- **`showHidden` stays** an undocumented filter parameter that may be used without login. It is covered by the
  noindex rule below, so it cannot create indexable variants. It does reveal sources marked hidden to whoever
  guesses the parameter; if that ever matters, put a random token in it.
- **The two applications stay separate** for now. The iframe on `shallwedance.org/where` stays until phase 3.

## Phase 1 — make the public pages indexable (done, 2026-11-08)

- [x] **Fixed the document.** `month.html`/`list.html` passed their own `<head>` and `<body>` into
      `template.html`, which inserted them inside its own, so the served HTML had two of each. They now pass
      named fragments (`pageHead`/`pageBody`) that the layout inserts as content.
- [x] **A real head** in `template.html`: `charset`, `viewport`, a title per view, meta description, canonical,
      robots, Open Graph, `rel="alternate"` for the ical feed, and `WebSite` JSON-LD.
- [x] **`PageMeta`** computes title/description/canonical/robots in one pure place. The bare calendar is the
      page; the list view and **every query string variant** are `noindex, follow` and point their canonical at
      `/`, so filtered variants cannot compete in the index.
- [x] **Internal links are clean**: the `?lat=&lon=&distance=` that every link used to carry is gone, so the
      bare pages are reachable by following links.
- [x] **`/robots.txt`**, generated per deployment: the reader host allows everything and names its sitemap, the
      writer host disallows everything.
- [x] **`/sitemap.xml`** with the calendar (the only indexable page so far).
- [x] **`X-Robots-Tag: noindex, nofollow`** on `where-admin.shallwedance.org`, which serves the same public
      pages as the reader.
- [x] Tests: `PageMetaTest`, `PublicPageHtmlTest` (one head, one body, the head content, clean links),
      `RobotsAndSitemapTest`, `AdminHostNoIndexFilterTest`. App suite: 46 green.

Release notes:

- No URL changed; the ical feed and the iframe are untouched.
- After deploying, submit `https://where.shallwedance.org/sitemap.xml` in Search Console. A *Domain* property on
  `shallwedance.org` already covers the subdomain; the submission is what matters.
- Check after deploy: `curl -s https://where.shallwedance.org/ | head -40`, `/robots.txt`, `/sitemap.xml`, and
  `curl -sI https://where-admin.shallwedance.org/ | grep -i x-robots-tag`.

## Phase 2 — the pages that can actually rank

- [ ] `/locatie/{slug}` per `CalendarLocation` (its `name` is already unique): upcoming dates, address, map
      link, labels, links to the sources, and a link to the partner search. These are the pages for
      "dansavond Delft" and "Tanzabend Köln".
- [ ] `/evenement/{date}-{locatie}-{onderwerp}` per occurrence: `Event` JSON-LD (name, startDate/endDate,
      `Place` with the address, url, `offers` when the subject carries a price), linking to the venue and the
      calendar.
- [ ] Link them from the list view and the calendar tooltips, and let `?locationId=` redirect to the venue page.
- [ ] Extend the sitemap with the venue pages and the upcoming events. The app already deletes past events, so
      the sitemap stays to upcoming ones.
- [ ] `<lastmod>` is impossible today: entities have only `id` and a version, no timestamps. Either add
      created/updated columns or leave `lastmod` out (it is optional).
- [ ] Revisit the phase 1 choice: is `/list` the one that should be noindexed? If its text-rich table is the
      better search result, invert it (canonical `/` → `/list`).

## Phase 3 — the seam with shallwedance.org

- [ ] Replace the iframe on the main site's `/where` with a real page: the next few events (needs a small
      `GET /api/v1/event?limit=n` here — `CalendarResource` and `OpenApiConfig` already exist), each linking to
      its page here, plus "bekijk de volledige agenda".
- [ ] Then remove `/where` from `SeoRules.NOINDEX_PREFIXES` in the main project, give it a title/description and
      add it to the main sitemap.
- [ ] Cross-link both ways with descriptive anchors (here → "zoek een danspartner", there → venue/event pages).
      One canonical home per event: details here, never duplicated there.

## Phase 4 — optional: one domain

- [ ] Only if authority consolidation becomes the bottleneck: a Traefik path route on `shallwedance.org`, e.g.
      `/evenementen` → `dancemoments-reader-svc`, with `BASEURL=https://shallwedance.org/evenementen`, the
      hardcoded absolute paths fixed (`/logo`, `/bulma-checkbox-1.2.1.css`, htmx requests), a 301 from the
      subdomain and updated canonical/sitemap.
- Keep `/ical` stable: it is in people's calendar subscriptions.

## Nits found on the way (not done)

- [x] `WebMvcConfig` was not annotated `@Configuration`, so it was dead code (done 2026-12-12): it is a
      `@Configuration` now, registers `SupportedLocaleInterceptor`, and its duplicate `messageSource` bean is gone.
- [ ] The head loads htmx, idiomorph, Bulma and a FontAwesome kit from three CDNs. For Core Web Vitals,
      self-host or defer what the first paint does not need.
- [x] The weekday header in `month.html` was hardcoded English (done 2026-12-12): it is generated from
      `DayOfWeek.getDisplayName(TextStyle.FULL, locale)` for the request locale.
- [ ] Label and label-group names/descriptions are still English on the NL/DE pages, so the filter form reads
      mixed-language. A translation path for them (the same table idea, per entity) is the follow-up.
- [ ] The month header may ellipsise longer German weekday names ("Donnerstag") at narrow widths; consider
      `TextStyle.SHORT` below a breakpoint.
- [ ] `?lang=` on `/app` reaches the Vaadin servlet too. Harmless today because the admin is pinned to English,
      but it means the admin is not *guaranteed* English if someone links there with the parameter.
- [ ] The JVM default locale is pinned to English (`CalendarAggregateApplication.main`). `CalendarSource.nowFormatted`
      formats a source url with that default, so a source using a month name now gets English names; Vaadin number
      and date fields also follow it. Both are intended, but they are a visible change from the old NL default.
- [ ] `?lang=` on `/ical`, `/pub/ical`, `/sitemap.xml`, `/robots.txt` and `/logo` still writes a `Set-Cookie`
      (the interceptor is registered for every MVC handler). The bodies stay neutral, but a shared cache that
      respects cookies would stop caching them; restrict the interceptor's path patterns if that ever matters.

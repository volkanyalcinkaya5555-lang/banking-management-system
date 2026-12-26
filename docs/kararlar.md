# Design decisions

| Decision | Reason |
|---|---|
| Fictional name "Aldervale Bank" and `.example` email addresses | No real brands or real addresses |
| Session cookie with CSRF token instead of JWT | The UI shares the server's origin; less code, and a session can be ended at once |
| No frontend framework or chart library | The brief asks for HTML, CSS and JavaScript; the code stays readable without extra dependencies |
| In-memory H2 with sample data on every start | A reviewer sees a filled dashboard after one command |
| Transfers between own accounts are not income or spending | Otherwise the charts would show spending that never happened |
| Sample accounts open one month before the chart range | The opening deposits dwarfed every other column |
| Two blues in the charts | They fit the palette and pass a color vision check; the lighter one has low contrast, so a table view is included |
| H2 console disabled | It would require weaker security headers |
| Password checked before the disabled status | Strangers cannot find out which users are disabled |
| A lost response never says "try again" for a payment | The money may already have moved |
| Rejected: rate limiting, 2FA, email verification, paged admin lists, idempotency keys | Outside the scope; listed as limitations in the README |

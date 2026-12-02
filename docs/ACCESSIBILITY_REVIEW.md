# Accessibility review and human acceptance protocol

Scope: login, beneficiary portal, six administration views, four operator views, populated synthetic data; desktop and mobile. Automated checks cover axe WCAG 2/2.1 A and AA rule tags, layout overflow, keyboard interaction and Chromium accessible names/roles. These do not establish WCAG conformance.

## Human assistive-technology acceptance (not performed)

Use NVDA with Firefox or Chrome on Windows, plus VoiceOver/Safari or TalkBack/Chrome on a mobile device. Record tool and browser versions, viewport, date, route, role, input modality, expected and observed behavior, criterion, severity and evidence.

1. Login: labels, instructions, error messages and focus order; submit and return with keyboard alone.
2. Sidebar: current location announcement, logical tab order, drawer opening, focus confinement, Escape, focus restoration and no hidden interactive targets.
3. Beneficiaries and families: search, filters, forms, error association, dialogs, table headers and relationships, pagination.
4. Programs and events: status announcements, application and approval controls, disabled state explanations, edit dialogs.
5. Attention and follow-up: status text independent of color, form validation, scrollable tables, field descriptions.
6. Reports: chart alternatives, semantic headings, reading order, CSV/export controls and confidential print confirmation.
7. Users and portal: permissions, accessible controls, dynamic changes and account exit.
8. All pages: 200/400% zoom/reflow, text spacing, high contrast, reduced motion, speech output, meaningful reading order, accessible authentication and consistent help.

An independent human reviewer should record PASS, FAIL or NOT APPLICABLE per applicable success criterion, report defects and repeat after corrections. Do not prefill PASS. Do not claim WCAG certification from the browser accessibility tree or axe alone. Use only synthetic accounts and records for the review.

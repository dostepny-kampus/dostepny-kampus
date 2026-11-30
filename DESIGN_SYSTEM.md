# Dostępny Kampus — design system

## 1. Project overview

Native Android application in Jetpack Compose. The Mobile / Native profile applies.
The canonical screen requirements live in [wymagania-ekranow.md](docs/docs/ux/wymagania-ekranow.md).

## 2. Brand direction

Preserve the established “Karta miejsca” design: readable instructions, explicit action labels,
and accessibility signs whose shape and text carry meaning alongside color.

## 3. Color system

Use the generated Material theme from [tokeny.yml](docs/docs/ux/tokeny.yml), the sole source
of color values for both themes. No new colors are introduced by responsive layouts.

## 4. Typography system

Atkinson Hyperlegible Next; bodyLarge is 18 sp, weight 400, line height 28 sp.
Button labels use labelLarge and the shared emphasis weight (700). Respect system font scaling.

## 5. Layout system

`Modifier.readableWidth()` in `core:designsystem` centers a column of at most 560 dp when
available width reaches 600 dp. Apply it before fillMaxWidth/fillMaxSize. Narrow windows retain
their width. Text, fields, and actions share constraints at 100% and 200% font size.
Standard content padding remains 16 dp. Screen frames apply the column: ListScreenFrame and
ActionScreenFrame; CardListScreenFrame gives card lists the full window, where CardGrid sets columns
of at least 20.5 em (rule N8). Loading and staff problem messages keep a 35 em line in any frame.
Map lists, search, and sheets apply the column separately. Maps and floor plans retain the viewport.

AdaptiveScreen measures the header and actions against 25% of the current window height.
When they exceed the remaining budget, at any font size, they scroll with the content.
Help resets scroll position when its step changes.

## 6. Component system

Reuse `core:designsystem`: a screen with "Wstecz" starts from ListScreenFrame, CardListScreenFrame or ActionScreenFrame, not its own Surface and BackHeader; PinnedActionBar, PinnedButton, and the shared card actions.
Screen code owns navigation and state; shared components own presentation and layout.

Each element described in `docs/docs/ux/wymagania-ekranow.md` has one component, so a change of its look
happens in one place. Screen types are listed in the section "Typy ekranów" of that document.

| Element in the requirements | Component |
| --- | --- |
| Header with "Wstecz" | `bar/BackHeader` |
| Screen frame of a list screen: background, insets, reading column, header with "Wstecz" | `bar/ListScreenFrame` |
| Screen frame of a card list (rule N8): as above, content in the full window for `CardGrid` | `bar/CardListScreenFrame` |
| Screen frame of a form, step or decision screen; header and actions laid out by `AdaptiveScreen` | `bar/ActionScreenFrame` |
| Pinned elements within 25% of the window (rule 10), used inside the frames | `bar/AdaptiveScreen` |
| Pinned action bar and its buttons | `bar/PinnedActionBar`, `PinnedButton` |
| Compact outlined button in content | `card/OutlinedAction` |
| Action in a list item card | `card/CardAction` |
| Navigation row with icon and RTL-mirrored chevron | `card/NavigationRow`, `icon/ChevronIcons` |
| Text button | `card/TextAction` |
| List item card | `card/ListItemCard` |
| Information panel | `card/InfoPanel` |
| Section title (a heading for TalkBack) | `text/SectionTitle` |
| Item title: list card, building above its list (titleMedium, a heading for TalkBack) | `text/ItemTitle` |
| Link in text: underlined `primary`; bold only when it stands alone on its line after a label | `text/linkStyles` |
| Group with a title and a frame | `card/GroupContainer`, `card/GroupFrame` |
| Validation error with the "!" sign | `status/ProblemText`, sign `status/ImportantSign` |
| Loading state | `status/LoadingMessage` |
| Step indicator "Krok N z M" with a segmented bar | `step/StepProgress` |
| Shared staff states: offline, server error, no permission | `status/StaffProblemMessage` |
| Offline line and pill | `status/OfflineLine`, `status/OfflinePill` |
| Floor choice on V4 and C2 | `map/FloorPicker` |
| Choice of one option in a group (radio card) | `choice/ChoiceOption` |
| Severity choice and barrier type field | `marking/SeverityChoice`, `marking/BarrierTypeField` |
| Expanded or collapsed state of a button that reveals content, for TalkBack | `expand/expandStateDescription` |
| Keyboard focus ring (`primary`, 3 dp, 2 dp off the edge) on every element that can take keyboard focus, in its shape | `focus/focusRing` |
| Sheet over the map | `MapSheet` in `feature:map` |

A new shared element is added to this table in the same change that adds its component.

## 7. Card and section style

Preserve InfoPanel, GroupFrame, and ListItemCard with their generated spacing, shapes, and colors.
All three draw one surface, `card/CardSurface`: a new full-width card changes its look there.
Do not introduce another card style for wide windows.
Section titles use SectionTitle (titleLarge, a heading for TalkBack); screens do not restyle a
plain Text as a section title.

## 8. Icon system

Reuse NavigationIcons and the shared accessibility and barrier signs. Decorative icons have no
spoken description; meaningful icons retain a textual label.

## 9. Image and asset rules

Preserve user photos and map assets. Descriptions and photo controls belong to the reading
column; map geometry remains independent of the text width.

## 10. Animation and interaction system

Retain existing navigation and map movement. Responsive width changes introduce no animation.

## 11. Accessibility rules

Follow NFR-16 through NFR-22 and NFR-51/52. Touch targets are at least 48 dp; text wraps at
large sizes. Reading columns target at most 75 characters per typical bodyLarge line.
Never restrict a map viewport to achieve text measure.

## 12. Review rules

Preserve the project's palette and component vocabulary. Review narrow, wide, and 200% layouts.
The width change's weakest point is the map/content boundary: review it explicitly to avoid
shrinking map geometry. Shared route constraints and separate map panels keep that boundary clear.

## 13. Future screen instructions

New non-map routes inherit the shell's reading column. New text panels over a map must apply
the shared modifier themselves. Reuse existing tokens and components.

## 14. Update policy

Update this guide when shared layout behavior changes. Edit visual values in tokeny.yml and
screen behavior in wymagania-ekranow.md; do not create a second independent token source.

| # | Question | Answer |
|---|----------|--------|
| 1 | How should GET /api/students treat leading or trailing spaces in a non-blank filter, e.g. className=' 10A '? Today the SPA trims values before saving, but the API itself does not. | Trim the parameters (Recommended) |
| 2 | In the partial name search, how should the SQL wildcard characters % and _ be treated? For example, name=% . | Literal characters (Recommended) |
| 3 | What should happen when a filter is longer than the stored field allows (name over 100 characters, className over 50)? | 200 with empty list (Recommended) |
| 4 | What order should the student list be returned in? Today findAll() specifies no order. | Leave unspecified (Recommended) |
| 5 | Should matching ignore accents as well as case? For example, should name=jose find a student named 'José'? | Case-insensitive only (Recommended) |
| 6 | What should happen if a filter is repeated, e.g. ?className=10A&className=11B? By default Spring reads this as the single text '10A,11B'. | 400 ProblemDetail |
| 7 | The issue allows a 'class dropdown/input' in the SPA. Which class filter control do you want? | Dropdown, built in SPA (Recommended) |
| 8 | When should the SPA reload the list as the user types in the name search field? | Live with debounce after 2 characters typed. |
| 9 | You chose live name search after 2 characters (assume 2 or more after trimming, with about 300 ms debounce). What should the table show while the name field holds only 1 character? | Ignore the name (Recommended) |
| 10 | Does the 2-character minimum for name search apply only to the SPA, or to the API as well? | SPA only (Recommended) |
| 11 | You chose 400 for repeated filters. Should that also apply when a repeated occurrence is blank, e.g. ?name=&name=Al? | Yes, any repeat (Recommended) |
| 12 | What should the 400 ProblemDetail for a repeated filter contain? | Name the parameter (Recommended) |
| 13 | In the class dropdown, how should class names that differ only by case (e.g. '10A' and '10a') be listed? The API filter matches them as the same class. | One merged option (Recommended) |
| 14 | Example: the class dropdown is set to 10A and Alice is the only student in 10A. You delete Alice (or edit her class to 11B). No student is in 10A anymore, so what should the screen do next? | Reset to All classes (Recommended) |
| 15 | If you add or edit a student while filters are active and the saved student no longer matches them (e.g. filtering by 10A and adding a student in 11B), what should happen? | Option 1, but you have to notify the user that the user was successfully saved |
| 16 | What should the student table show when there are no rows, either because the active filters match nothing or because no students exist? | Option 1 partially. For filtered results is ok, but when unfiltered an empty should show 'No results found' |
| 17 | What should the 'Clear filters' button do to the add/edit student form, for example while a student is being edited? | Also reset the form |
| 18 | Should the selected filters survive a browser page refresh? | No (Recommended) |
| 19 | You want the user notified when a student is saved successfully. When should the SPA show that notification? | Every add and update (Recommended) |
| 20 | How should the successful-save notification look and disappear? | Inline, auto-hides (Recommended) |
| 21 | In the current tests, data created over HTTP is not rolled back: with a random port, @Transactional on the test does not cover server requests. How should the new filter tests stay independent? | Unique values per test (Recommended) |
| 22 | The issue lists five minimum test scenarios (class, partial name, combined, no matches, no parameters). Should the tests also cover the extra rules agreed here? | Cover agreed rules (Recommended) |

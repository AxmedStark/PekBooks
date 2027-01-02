# Changelog

All notable changes to PekBooks will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.20] - 2027-01-02
### Added
- **Find Books:** The new "Find books" on the first screen searches almost every book there is by title, author or ISBN, and shows covers, authors and years. More books load when you reach the end of the list. The list comes from [Open Library](https://openlibrary.org), and the screen says that what you type is sent there.

## [0.1.19] - 2027-01-02
### Added
- **Book Search, First Part:** The app can now ask [Open Library](https://openlibrary.org) for books by title, author or ISBN. There is no screen for it yet. For this the app may use the internet from now on. Books still can't, and nothing about your own files is sent.

## [0.1.18] - 2027-01-02
### Added
- **Choose the Alphabet:** If a text file (TXT) shows wrong letters, you can now choose another alphabet under "How the text looks". Unicode, three Cyrillic ones, Turkish and Central European are there. The choice is kept for each book, and you stay near the same place.

## [0.1.17] - 2027-01-02
### Fixed
- **New Book on Top:** A book that you open from another app while you read something else is now at the top of "My books" when you go back. Before, it was hidden above the first book until you pulled the list down.
- **Marked Words:** The words you searched for stay marked when you turn the phone.

## [0.1.16] - 2027-01-02
### Added
- **Search in a Book:** Tap the magnifying glass at the top of a book and type some words. The list shows every place that has them, with the text around it. A tap opens the page with the words marked, and Back returns to where you were reading. PDF books can't be searched yet.

## [0.1.15] - 2027-01-02
### Added
- **Bookmarks:** Tap the bookmark at the top of a book to mark the page, and tap again to take the mark off. The list next to it shows all bookmarks of the book, with their chapter and how far they are in the book. This works for PDF books too.

## [0.1.14] - 2027-01-02
### Added
- **Back to the Text:** After a tap on a note or on another link inside the book, Back returns to the page where you were. After some more pages you are reading there, and Back leaves the book again.
### Fixed
- **Links to a Place:** A link to another place in the same chapter no longer stops between two pages, and a note opens at the note and not at the first page of the notes.

## [0.1.13] - 2027-01-02
### Added
- **Open With PekBooks:** Tap a book in the browser's downloads, in a file app or in a message, and choose PekBooks. It makes its own copy and opens it, and the book stays in "My books".

## [0.1.12] - 2027-01-01
### Added
- **PDF Books:** PekBooks opens PDF files. Swipe to turn a page, use two fingers or a double tap to zoom in. It opens again at the page where you stopped, and the first page is its cover in "My books". PDF files are drawn in a process without any rights, so a harmful one can't reach your books.

## [0.1.11] - 2027-01-01
### Fixed
- **Faster Opening:** Long books open faster, and the app no longer stands still for some seconds while it counts their pages.

## [0.1.10] - 2027-01-01
### Added
- **TXT Books:** PekBooks opens text files too, in the same reader. It finds out by itself how the letters are written, also in old Russian and Turkish files, makes a contents list from lines like "Chapter 1", and puts lines together that were cut at the edge of a page.

## [0.1.9] - 2027-01-01
### Added
- **A Folder of Books:** Choose the folder where you keep your books, and "My books" lists the EPUB and FB2 files in it, also from the folders inside. Pull down to look for new ones. A book that you open moves up to your opened books. PekBooks can read only this folder, and removing it from the app leaves your files where they are.

## [0.1.8] - 2026-12-31
### Added
- **Covers:** "My books" shows the cover of each book. The app keeps only a small picture of it.

## [0.1.7] - 2026-12-31
### Added
- **My Books:** The first screen lists the books you opened, with the author and how far you have read. The last one you read comes first, and one tap opens it again. A book can be removed: only the copy in PekBooks is deleted, your own file stays.

## [0.1.6] - 2026-12-31
### Fixed
- **First Lines of a Book:** The bars at the top and bottom covered the first and last lines of a page when a book was opened. Now a book opens without them, and a tap in the middle of the page shows them.

## [0.1.5] - 2026-12-31
### Added
- **FB2 Books:** "Open a book" also opens FB2 files, alone or in a zip, with chapters, notes, poems and pictures. Old Russian encodings work, and a file without its end shows what is there.

## [0.1.4] - 2026-12-31
### Fixed
- **Crash with Harmful Books:** A book with thousands of chapters inside each other closed the app. Now the app says that the file is damaged.

## [0.1.3] - 2026-12-31
### Added
- **How the Text Looks:** A new button in the reader changes the text size, the font, the colors (light, sepia or dark) and the margins. The page shows every change at once, and all books keep it.

## [0.1.2] - 2026-12-31
### Added
- **Reading:** "Open a book" opens an EPUB file from the phone in the new reading screen. Turn the pages with a swipe or a tap at the edges, a tap in the middle hides and shows the bars. This also works in books with a fixed layout. The contents list goes to a chapter.
- **Continuing:** A book opens where it was left. The app keeps its own copy of an opened book, so this also works when the file is moved.
- **Links:** A link to the internet shows its address first and opens in the browser only after a yes.

## [0.1.1] - 2026-12-31
### Added
- **Opening EPUB Books:** The new module `core:book` opens an EPUB file and tells the reader what is wrong when it can't: not a book, broken, too large or with copy protection. No screen uses it yet.
- **Safe Books:** A book can't run programs, load anything from the internet or leave its own files. Scripts, forms and outside addresses are removed from every page before the reader sees it, and each page gets rules that forbid them once more. The number and size of files in a book are limited.
- **Unusual File Names:** Pictures with names like `map [2].png` are shown and do not crash the reader.

## [0.1.0] - 2026-12-31
### Added
- **First App:** PekBooks can be built and opened. It shows its name and has the duck with a "PekBooks" sign as its icon, but no books yet.
- **Shared Code:** The build, the design and the test tools come from `pek-platform`, the same as in PekSeries and PekComics.
- **Checks:** Every pull request is checked on GitHub: code format, detekt, lint, all tests with their coverage, the debug and the release build. Dependabot suggests updates once a week.

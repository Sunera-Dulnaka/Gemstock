# gemstock-pocket (C++17)

Exhibition halls often have weak Wi-Fi. `gemstock-pocket` finds any stone by its code with no
network at all: export your stones once before the show, and on the day type a code into the
laptop to see the price, weight, clarity, origin and certificate at once.

C++ fits this job: one small native program that starts instantly on any laptop, with no runtime
to install, and looks codes up in a prefix tree as fast as they are typed.

```
$ gemstock-pocket stones.csv
  18 stones loaded from stones.csv. Type a code, :s for a summary, :q to quit.

code> bs 0002

  BS-0002   Available
  Blue Sapphire, Cornflower Blue

    $6,400     $3,122 per ct

  Weight       2.05 ct
  Shape        Cushion
  Clarity      Loupe clean
  Origin       Sri Lanka
  Treatment    Heated
  Certificate  GIA, No. 6245019872
  Kept in      Box A / Row 1

code> sp
  2 codes start with sp:
    SP-0001  Spinel, 2.7 ct
    SP-0002  Spinel, 3.88 ct
```

In a colour terminal the price is shown on the same brass band as in the app.

## Use it

1. In the app, open Inventory and choose Export CSV.
2. Run `gemstock-pocket gemstock-stones.csv` and type codes.

| Command | What it does |
|---|---|
| `gemstock-pocket FILE` | Type codes, see each stone. `:s` for a summary, `:q` to quit. |
| `gemstock-pocket FILE --find CODE` | Print one stone and exit (exit code 1 if not found). |
| `gemstock-pocket FILE --summary` | Stones, carats and asking value still in hand. |
| `--no-color` | Plain text, for printing or piping. `NO_COLOR` is respected too. |

Codes match the same way as on the server: `bs 0001`, `BS0001` and `bs-0001` all find `BS-0001`.
Typing the first letters lists every code that starts with them.

## Build and test

```bash
cmake -S . -B build
cmake --build build
ctest --test-dir build --output-on-failure
```

It needs only a C++17 compiler (GCC, Clang or MSVC) and CMake 3.16 or newer. It builds with
`-Wall -Wextra -Wpedantic -Wshadow -Wconversion` and no warnings, and its tests also pass under
AddressSanitizer and UndefinedBehaviorSanitizer.

## Layout

```
include/pocket/   csv.hpp, stone.hpp, code_index.hpp, format.hpp
src/csv.cpp         RFC 4180 reader
src/stone.cpp       reads the Gemstock export columns
src/code_index.cpp  exact and forgiving code lookup, prefix tree for type-ahead
src/format.cpp      the stone card, money and summary
src/countries.inc   ISO country names, generated from the app's catalogue
src/main.cpp        the command line
tests/              11 unit tests plus two command line tests, run by ctest
```

import { useEffect, useId, useMemo, useRef, useState, type ReactNode } from "react";

export interface PickerOption {
  value: string;
  label: string;
  /** Shown before the label: a flag, a colour dot. */
  lead?: ReactNode;
  /** Options with the same group are listed under one heading. */
  group?: string;
}

/**
 * A searchable dropdown: type a few letters ("sap", "sri") to narrow the list,
 * use the arrow keys and Enter, or tap. Used for gemstones and countries.
 */
export function Picker({ id, value, options, placeholder, onChange }: {
  id: string;
  value: string | undefined;
  options: PickerOption[];
  placeholder: string;
  onChange: (value: string) => void;
}) {
  const listId = useId();
  const [open, setOpen] = useState(false);
  const [text, setText] = useState("");
  const [active, setActive] = useState(0);
  const boxRef = useRef<HTMLDivElement>(null);
  const selected = options.find((o) => o.value === value);

  const shown = useMemo(() => {
    const q = text.trim().toLowerCase();
    if (!q) return options;
    const seen = new Set<string>();
    return options
      .filter((o) => o.label.toLowerCase().includes(q) || o.value.toLowerCase() === q)
      .filter((o) => (seen.has(o.value) ? false : (seen.add(o.value), true)))
      .map((o) => ({ ...o, group: undefined }));
  }, [options, text]);

  useEffect(() => {
    if (!open) return;
    const close = (e: MouseEvent) => {
      if (!boxRef.current?.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", close);
    return () => document.removeEventListener("mousedown", close);
  }, [open]);

  useEffect(() => {
    if (open) document.getElementById(`${listId}-${active}`)?.scrollIntoView?.({ block: "nearest" });
  }, [active, open, listId]);

  function choose(option: PickerOption | undefined) {
    if (!option) return;
    onChange(option.value);
    setText("");
    setOpen(false);
  }

  let lastGroup: string | undefined;
  return (
    <div className="picker" ref={boxRef}>
      <div className="picker-input">
        {!open && selected?.lead}
        <input
          id={id}
          role="combobox"
          aria-expanded={open}
          aria-controls={listId}
          aria-activedescendant={open ? `${listId}-${active}` : undefined}
          aria-autocomplete="list"
          autoComplete="off"
          placeholder={selected ? selected.label : placeholder}
          value={open ? text : selected?.label ?? ""}
          onFocus={() => {
            setOpen(true);
            setActive(0);
          }}
          onClick={() => setOpen(true)}
          onChange={(e) => {
            setText(e.target.value);
            setActive(0);
            setOpen(true);
          }}
          onKeyDown={(e) => {
            if (e.key === "ArrowDown") {
              e.preventDefault();
              setOpen(true);
              setActive((a) => Math.min(a + 1, shown.length - 1));
            } else if (e.key === "ArrowUp") {
              e.preventDefault();
              setActive((a) => Math.max(a - 1, 0));
            } else if (e.key === "Enter" && open) {
              e.preventDefault();
              choose(shown[active]);
            } else if (e.key === "Escape") {
              setOpen(false);
            }
          }}
        />
      </div>
      {open && (
        <ul className="picker-list" id={listId} role="listbox">
          {shown.length === 0 && <li className="picker-empty">No match for “{text}”</li>}
          {shown.map((o, i) => {
            const heading = o.group && o.group !== lastGroup ? o.group : undefined;
            lastGroup = o.group;
            return (
              <li key={`${o.group ?? ""}${o.value}`} role="presentation">
                {heading && <span className="picker-group">{heading}</span>}
                <div
                  id={`${listId}-${i}`}
                  role="option"
                  aria-selected={o.value === value}
                  className={`picker-option ${i === active ? "active" : ""}`}
                  onMouseDown={(e) => e.preventDefault()}
                  onMouseEnter={() => setActive(i)}
                  onClick={() => choose(o)}
                >
                  {o.lead}
                  <span>{o.label}</span>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}

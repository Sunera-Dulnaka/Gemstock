import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Picker } from "./Picker";

const options = [
  { value: "LK", label: "Sri Lanka", group: "Main gem origins" },
  { value: "MZ", label: "Mozambique", group: "Main gem origins" },
  { value: "LK", label: "Sri Lanka", group: "All countries" },
  { value: "SE", label: "Sweden", group: "All countries" },
];

describe("Picker", () => {
  it("narrows the list as you type and picks with Enter", async () => {
    const onChange = vi.fn();
    render(<Picker id="origin" value={undefined} options={options} placeholder="Choose" onChange={onChange} />);
    const input = screen.getByRole("combobox");
    await userEvent.type(input, "sri");
    const shown = screen.getAllByRole("option");
    expect(shown).toHaveLength(1); // Sri Lanka appears once, not once per group
    await userEvent.keyboard("{Enter}");
    expect(onChange).toHaveBeenCalledWith("LK");
  });

  it("shows group headings before typing", async () => {
    render(<Picker id="origin" value={undefined} options={options} placeholder="Choose" onChange={() => {}} />);
    await userEvent.click(screen.getByRole("combobox"));
    expect(screen.getByText("Main gem origins")).toBeInTheDocument();
    expect(screen.getByText("All countries")).toBeInTheDocument();
  });

  it("explains when nothing matches", async () => {
    render(<Picker id="origin" value={undefined} options={options} placeholder="Choose" onChange={() => {}} />);
    await userEvent.type(screen.getByRole("combobox"), "zzz");
    expect(screen.getByText("No match for “zzz”")).toBeInTheDocument();
  });
});

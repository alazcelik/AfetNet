# AfetNet node case

`afetnet_case.scad`: rugged handheld case (rounded body, grip grooves, chamfered screen window, antenna fin on top). Preview: `preview.png`.
E22 + OLED stack. Ready-made STLs: `afetnet_base.stl`, `afetnet_lid_096.stl` (node) / `afetnet_lid_13.stl` (base station) (default sizes). To change sizes, open the .scad, set `PART = "base"` / `"lid"`, press F6, export STL.

- **Mounting:** the board's downward header pins drop into two slotted rails
  (2.8 mm slots, generous); the black pin spacers rest on the rails.
- **USB-C** hole in one short end wall, lined up with the board's USB.
- **Screen window** in the lid. **Cable room:** 6 mm extra at the short end opposite the USB (`cable_gap`).
- **Antenna:** a 42 × 12 mm fin sticks out of the top end; stick the PCB antenna on its top face. The u.FL cable goes through a 6 mm hole just above the fin.
  the PCB antenna's adhesive, with a 6 mm hole next to it for the u.FL plug.
- Print: PLA/PETG, 0.2 mm layers, base open side up, lid lip side up, no supports.

**Measure these with calipers first** (marked `VERIFY` in the file; my values
come from your ruler photos): board 63 × 26 mm, pin-row spacing 22.86 mm,
pins below spacer 6 mm, stack height above the PCB 21 mm, screen position, and
where the E22's IPEX sits (for the u.FL hole). Change the numbers at the top of
the file, nothing else needs editing.

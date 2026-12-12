# AfetNet node case

`afetnet_case.scad` (OpenSCAD, free): a base + snap-in lid for the ESP32-S3 +
E22 + OLED stack. Ready-made STLs: `afetnet_base.stl`, `afetnet_lid.stl` (default sizes). To change sizes, open the .scad, set `PART = "base"` / `"lid"`, press F6, export STL.

- **Mounting:** the board's downward header pins drop into two slotted rails
  (2.8 mm slots, generous); the black pin spacers rest on the rails.
- **USB-C** hole in one short end wall, lined up with the board's USB.
- **Screen window** in the lid. **Cable room:** 6 mm extra at the short end opposite the USB (`cable_gap`).
- **Antenna:** a flat 46 × 12 mm pad on the outside of the other long wall for
  the PCB antenna's adhesive, with a 6 mm hole next to it for the u.FL plug.
- Print: PLA/PETG, 0.2 mm layers, base open side up, lid lip side up, no supports.

**Measure these with calipers first** (marked `VERIFY` in the file; my values
come from your ruler photos): board 63 × 26 mm, pin-row spacing 22.86 mm,
pins below spacer 6 mm, stack height above the PCB 21 mm, screen position, and
where the E22's IPEX sits (for the u.FL hole). Change the numbers at the top of
the file, nothing else needs editing.

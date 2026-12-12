# AfetNet node case

Two-part rugged handheld (`afetnet_case.scad`, OpenSCAD). Preview: `preview.png`.

- `afetnet_base_096.stl` (portable node) / `afetnet_base_13.stl` (base station, wider for the 1.3" OLED board): body. The board's header pins drop into two slotted rails
  (2.8 mm slots, 1 mm clearance all round). USB-C opening at the bottom end,
  6 mm cable room at the top end, raised diagonal grip ribs on both long sides.
- `afetnet_lid_096.stl` (portable node, 0.96" OLED) / `afetnet_lid_13.stl`
  (base station, 1.3" OLED): front plate with chamfered screen window and
  diagonal vent slots.
- **Screws:** 4× M3 × 12 countersunk. Lid holes 3.4 mm, body holes 2.8 mm (the screw cuts its own thread).
  For M3 bolts with heat-set inserts, set `screw_d = 4.0` and re-export.
- **Antenna:** 42 × 12 mm fin at the top-right; stick the PCB antenna on its
  top face. The u.FL cable passes through the 6 mm hole just above the fin.
- **Print:** PLA/PETG, 0.2 mm layers, no supports. Base back-side down (fin flat
  on the bed); lid outside face down.

The inside is wide enough that the OLED module board fits inside the lid's lip
(0.96": 29.5 mm opening for a 27.8 mm board).

**Measure before printing** (marked `VERIFY` at the top of the .scad):
pin-row spacing 22.86 mm, stack height above the PCB 21 mm, pins below spacer
6 mm, board 63 × 26 mm, screen centre 22 mm from the USB edge. Change the
numbers and re-export (`PART` = "base"/"lid", `SCREEN` = "0.96"/"1.3", F6, Export STL).

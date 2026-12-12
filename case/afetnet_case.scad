// AfetNet handheld node case (ESP32-S3 board + E22 + OLED stack). OpenSCAD.
// Two-part rugged handheld: rounded body with corner screw lobes, flat front
// plate held by 4 screws, chamfered screen window, diagonal vent slots,
// flat antenna fin on the top-right for the stick-on PCB antenna.
// All in mm. Values marked VERIFY come from ruler photos: check with calipers.
PART = "both";          // "base", "lid" or "both"

// ---- electronics (VERIFY) ----
board_l   = 63;   // ESP32 board length (USB end -> other end)          VERIFY
board_w   = 26;   // ESP32 board width                                  VERIFY
pcb_t     = 1.6;
row_pitch = 22.86;// distance between the two header-pin rows (centres) VERIFY
pin_span  = 56;   // length of one 22-pin row
pin_drop  = 6;    // pins sticking out below the black spacer            VERIFY
spacer_t  = 2.5;  // black plastic header spacer
stack_h   = 21;   // top of ESP32 PCB to top of OLED                    VERIFY
usb_w = 9.5; usb_h = 3.4; usb_z = 1.7;     // USB-C plug; centre above PCB top
SCREEN = "0.96";   // "0.96" (SSD1306 node) or "1.3" (Waveshare SH1106 base)
// window = the screen's lit area + 1 mm each side (0.96": 21.7 x 10.9, 1.3": 29.4 x 14.7)
win_l = SCREEN == "1.3" ? 31.5 : 24;   // along the case length
win_w = SCREEN == "1.3" ? 17   : 13;   // across the case
win_from_usb = 22;   // board's USB edge -> centre of the lit area     VERIFY
win_y_off = 0;       // + moves the window sideways                   VERIFY

// ---- case ----
tol = 1.0; wall = 2.4; floor_t = 2.0; r = 4;   // r = corner radius
cable_gap = 6;    // extra room at the top end (opposite USB) for wires
lid_t = 3.0; lip_h = 2.0; fit = 0.35; slot_w = 2.8;
// 4 corner M3 screws: lid holes 3.4 (clearance), body holes 2.8 (an M3 screw cuts its own thread in the plastic; for heat-set inserts set screw_d = 4.0)
screw_d = 2.8; screw_clear = 3.4; head_d = 6.2; head_h = 1.6; lobe_r = 4.0;
// antenna fin on the top end: stick the PCB antenna (about 40 x 10) on it
fin_l = 47.5; fin_w = 12; fin_t = 3.5; ufl_d = 6;

// ---- derived ----
oled_mod = SCREEN == "1.3" ? 36 : 28;   // OLED module board: 0.96" is 27.3 x 27.8, Waveshare 1.3" about 35.4 x 33.5  VERIFY
in_l = board_l + 2*tol + cable_gap;
in_w = max(board_w + 2*tol, oled_mod + 2*fit + 2.4 + 1.5);   // inside width: OLED fits inside the lid lip
rail_h = pin_drop + 0.5;
pcb_z  = floor_t + rail_h + spacer_t;
in_h   = rail_h + spacer_t + pcb_t + stack_h + 1;
L = in_l + 2*wall; W = in_w + 2*wall; H = floor_t + in_h;   // body height (lid on top)
bx = wall + tol; by = wall + (in_w - board_w)/2; bcy = by + board_w/2;
fin_y = W - fin_w + 2;                    // fin at the top-right corner, like a radio
sc = [[0, 0], [L, 0], [0, W], [L, W]];  // screw centres

module rrect(l, w, h, rr) {
  hull() for (x = [rr, l - rr], y = [rr, w - rr]) translate([x, y, 0]) cylinder(r = rr, h = h, $fn = 40);
}
module outline(h) {                    // chunky rounded body enclosing the 4 screw bosses
  hull() for (c = sc) translate([c[0], c[1], 0]) cylinder(r = lobe_r, h = h, $fn = 40);
}

module grip(yface, dir) {              // raised diagonal grip ribs on a long side
  for (x = [14 : 6.5 : L - 14]) translate([x, yface, H/2 - 1]) rotate([0, -50, 0])
    hull() for (d = [-11, 11]) translate([d, 0, 0]) rotate([dir * -90, 0, 0])
      cylinder(r1 = 2, r2 = 1.4, h = 1.5, $fn = 20);
}

module rails() {                       // two rails; the header pins drop into their slots
  difference() {
    for (s = [-1, 1])
      translate([bx + (board_l - pin_span)/2 - 1, bcy + s*row_pitch/2 - 3, floor_t - 0.01])
        cube([pin_span + 2, 6, rail_h]);
    for (s = [-1, 1])
      translate([bx + (board_l - pin_span)/2, bcy + s*row_pitch/2 - slot_w/2, floor_t])
        cube([pin_span, slot_w, rail_h + 1]);
  }
}

module base() {
  rails();
  difference() {
    union() {
      hull() { translate([0, 0, 0]) linear_extrude(0.01) offset(delta = -1.5) projection() outline(1);
               translate([0, 0, 1.5]) outline(H - 1.5); }
      // antenna fin (prints flat on the bed; stick the PCB antenna on its top face)
      translate([L + lobe_r - 1, fin_y, 0]) hull() {
        cube([1, fin_w, fin_t + 4]);
        translate([6, 0, 0]) cube([1, fin_w, fin_t]);
        translate([fin_l - 2, 2, 0]) cylinder(r = 2, h = fin_t, $fn = 24);
        translate([fin_l - 2, fin_w - 2, 0]) cylinder(r = 2, h = fin_t, $fn = 24);
      }
      grip(-lobe_r + 0.01, -1); grip(W + lobe_r - 0.01, 1);
    }
    translate([wall, wall, floor_t]) cube([in_l, in_w, in_h + 1]);
    for (s = [-1, 1])                  // pin slots
      translate([bx + (board_l - pin_span)/2, bcy + s*row_pitch/2 - slot_w/2, floor_t])
        cube([pin_span, slot_w, rail_h + 1]);
    for (c = sc) translate([c[0], c[1], H - 12]) cylinder(d = screw_d, h = 13, $fn = 24);
    // USB-C opening with an outside chamfer
    translate([0, bcy, pcb_z + pcb_t + usb_z]) rotate([0, 90, 0])
      hull() { translate([0, 0, -lobe_r - 1]) cube([usb_h + 3, usb_w + 3, 0.01], center = true);
               translate([0, 0, wall + 1]) cube([usb_h + 3, usb_w + 3, 0.01], center = true);
               translate([0, 0, -lobe_r - 0.5]) cube([usb_h + 5, usb_w + 5, 0.01], center = true); }
    // u.FL cable hole through the top wall, just above the fin
    translate([L - wall - 1, fin_y + fin_w/2 - 2, fin_t + 4 + ufl_d/2 + 1])
      rotate([0, 90, 0]) cylinder(d = ufl_d, h = wall + lobe_r + 3, $fn = 32);
  }
}

module lid() {   // print outside face down
  difference() {
    union() {
      outline(lid_t);
      translate([wall + fit, wall + fit, lid_t - 0.01]) difference() {   // locating lip
        cube([in_l - 2*fit, in_w - 2*fit, lip_h]);
        translate([1.2, 1.2, -1]) cube([in_l - 2*fit - 2.4, in_w - 2*fit - 2.4, lip_h + 2]);
      }
    }
    for (c = sc) translate([c[0], c[1], 0]) {                           // screw holes
      translate([0, 0, -1]) cylinder(d = screw_clear, h = lid_t + 2, $fn = 24);
      translate([0, 0, -0.01]) cylinder(d1 = head_d, d2 = screw_clear, h = head_h, $fn = 24);
    }
    // screen window with 45 degree outside chamfer
    translate([bx + win_from_usb, bcy + win_y_off, 0]) hull() {
      translate([0, 0, lid_t + lip_h + 1]) cube([win_l, win_w, 0.01], center = true);
      translate([0, 0, 1.4]) cube([win_l, win_w, 0.01], center = true);
      translate([0, 0, -0.01]) cube([win_l + 2.8, win_w + 2.8, 0.02], center = true);
    }
    // diagonal vent slots above the screen
    vx0 = bx + win_from_usb + win_l/2 + 11;
    for (i = [0 : 3]) translate([vx0 + i*5, W/2, -1]) rotate([0, 0, 50])
      hull() for (d = [-7, 7]) translate([d, 0, 0]) cylinder(r = 1.4, h = lid_t + 2, $fn = 20);
  }
}

if (PART == "base" || PART == "both") base();
if (PART == "lid"  || PART == "both") translate([0, W + 15, 0]) lid();

// Lets the node's real code (firmware/src/mesh.h and node.h) run on a PC.
// This file only fakes the few Arduino things that code uses. The Python test
// loads one copy of the compiled library per node, so every node has its own
// memory, clock and history, just like real boards.
#include <algorithm>
#include <cctype>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <map>
#include <string>
using std::max;
using std::min;

class String {
  std::string s;
 public:
  String(const char *c = "") : s(c) {}
  String(const std::string &x) : s(x) {}
  String(int n) : s(std::to_string(n)) {}
  String(unsigned n) : s(std::to_string(n)) {}
  String(float f, int digits) { char b[40]; snprintf(b, sizeof b, "%.*f", digits, f); s = b; }
  unsigned length() const { return s.size(); }
  const char *c_str() const { return s.c_str(); }
  char operator[](unsigned i) const { return i < s.size() ? s[i] : 0; }
  const char *begin() const { return s.data(); }
  const char *end() const { return s.data() + s.size(); }
  String substring(unsigned a) const { return substring(a, s.size()); }
  String substring(unsigned a, unsigned b) const {
    if (a > b) std::swap(a, b);
    if (a >= s.size()) return "";
    return s.substr(a, b - a);
  }
  int indexOf(char c, unsigned from = 0) const { auto i = s.find(c, from); return i == std::string::npos ? -1 : (int)i; }
  bool startsWith(const String &p) const { return s.compare(0, p.s.size(), p.s) == 0; }
  void trim() {
    while (!s.empty() && isspace((unsigned char)s.back())) s.pop_back();
    while (!s.empty() && isspace((unsigned char)s.front())) s.erase(0, 1);
  }
  long toInt() const { return atol(s.c_str()); }
  String &operator+=(const String &o) { s += o.s; return *this; }
  friend String operator+(const String &a, const String &b) { return String(a.s + b.s); }
  friend bool operator==(const String &a, const String &b) { return a.s == b.s; }
  friend bool operator!=(const String &a, const String &b) { return a.s != b.s; }
};
template <class T> T constrain(T x, T a, T b) { return x < a ? a : x > b ? b : x; }

struct Preferences {                    // flash storage: here just memory
  std::map<std::string, std::string> m;
  bool begin(const char *, bool) { return true; }
  void end() {}
  void putString(const char *k, const String &v) { m[k] = v.c_str(); }
  String getString(const char *k, const char *d) { return m.count(k) ? String(m[k]) : String(d); }
  void putInt(const char *k, int v) { m[k] = std::to_string(v); }
  int getInt(const char *k, int d) { return m.count(k) ? atoi(m[k].c_str()) : d; }
  void putBool(const char *k, bool v) { putInt(k, v); }
  bool getBool(const char *k, bool d) { return getInt(k, d); }
};

static uint32_t now = 0, rng = 1;
uint32_t millis() { return now; }
uint32_t esp_random() { rng ^= rng << 13; rng ^= rng >> 17; rng ^= rng << 5; return rng; }

#include "../../firmware/src/config.h"
#include "../../firmware/src/node.h"

// The Python side plays the radio and the phone.
static int (*onSend)(const char *packet, int dBm);     // returns the airtime in ms
static int (*isBusy)();
static void (*onPhone)(const char *line);

bool radioSend(String packet, int dBm) { now += onSend(packet.c_str(), dBm); return true; }
bool radioBusy() { return isBusy(); }
void radioWaitQuiet() {}
void tellPhone(const String &line) { onPhone(line.c_str()); }
void flash(uint8_t, uint8_t, uint8_t) {}

extern "C" {
void start(const char *id, uint32_t seed, int (*send)(const char *, int), int (*busy)(), void (*phone)(const char *)) {
  snprintf(myId, sizeof myId, "%s", id);
  rng = seed; onSend = send; isBusy = busy; onPhone = phone;
  loadSettings();
  loadHistory();
}
void setClock(uint32_t t) { now = t; }
uint32_t getClock() { return now; }
void loopOnce() { retryUnanswered(); sendDueFrames(); }
void receive(const char *packet, float rssi, float snr) { onRadioPacket(packet, rssi, snr); }
const char *command(const char *line, int publicPage) {
  static std::string reply;
  reply = runCommand(line, publicPage).c_str();
  return reply.c_str();
}
}

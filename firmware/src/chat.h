#pragma once
#include <Preferences.h>
#include <WebServer.h>
#include <WiFi.h>
#include "page.h"

WebServer web(80);
Preferences store;
constexpr int capacity = 16;
String history[capacity];
unsigned sequence = 0;
bool storageOK = false;

// A1|source|random ID|room|nickname|text. Only text may contain pipes.
bool hexId(const String &s, unsigned size) {
  if (s.length() != size) return false;
  for (char c : s) if (!isxdigit((unsigned char)c)) return false;
  return true;
}

bool validFrame(const String &line, bool incoming) {
  if (line.length() > 200 || !line.startsWith("A1|")) return false;
  for (char c : line) if ((unsigned char)c < 32) return false;
  String fields[4];
  int start = 3;
  for (String &field : fields) {
    int end = line.indexOf('|', start);
    if (end <= start) return false;
    field = line.substring(start, end);
    start = end + 1;
  }
  String &source = fields[0], &room = fields[2];
  if (!hexId(source,4) || !hexId(fields[1],8) || fields[3].length() > 20 ||
      start >= line.length() || line.length()-start > 140) return false;
  if (incoming && source == myId) return false;
  if (room == "*") return true;
  if (room == "~") return !incoming;
  if (room.startsWith("#")) return room.length()>1 && room.length()<=21;
  return room.startsWith("@") && hexId(room.substring(1),4) &&
         (incoming ? room.substring(1)==myId : room.substring(1)!=myId);
}

// One NVS record per message. Recover the write position from the newest slot.
String slotKey(unsigned i) { return "m" + String(i); }

void remember(const String &line) {
  unsigned slot = sequence++ % capacity;
  history[slot] = line;
  if (storageOK && !store.putString(slotKey(slot).c_str(), String(sequence)+"|"+line))
    storageOK = false;
}

void startChat() {
  storageOK = store.begin("chat", false);
  if (storageOK) {
    for (unsigned i=0; i<capacity; i++) {
      String record = store.getString(slotKey(i).c_str(), "");
      if (!record.length()) continue;
      unsigned n = record.toInt();
      if (n > sequence) sequence = n;
      history[i] = record.substring(record.indexOf('|')+1);
    }
  }
  WiFi.mode(WIFI_AP);
  if (!WiFi.softAP(("AfetNet-"+String(myId)).c_str())) {
    Serial.println("Hotspot failed");
    return;
  }
  Serial.println(WiFi.softAPIP());
  web.on("/", HTTP_GET, [](){ web.send_P(200,"text/html; charset=utf-8",page); });
  web.on("/history", HTTP_GET, [](){
    String data;
    data.reserve(3300);
    data += myId;
    if (!storageOK) data += " RAM";
    for (unsigned i=0; i<capacity; i++) {
      String &line = history[(sequence+i)%capacity];
      if (line.length()) data += "\n"+line;
    }
    web.sendHeader("Cache-Control","no-store");
    web.send(200,"text/plain",data);
  });
  web.on("/send", HTTP_POST, [](){
    char id[9];
    snprintf(id,sizeof id,"%08X",(unsigned)esp_random());
    String line = "A1|"+String(myId)+"|"+id+"|"+web.arg("plain");
    if (web.arg("node") != myId || !validFrame(line,false)) {
      web.send(400,"text/plain","Check node, name and message length");
      return;
    }
    if (!line.startsWith("~|",17)) {
      String error = transmitText(line);
      if (error.length()) {
        web.send(503,"text/plain",error);
        return;
      }
    }
    remember(line);
    web.send(200,"text/plain",line);
  });
  web.begin();
}

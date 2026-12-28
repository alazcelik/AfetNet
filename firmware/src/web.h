#pragma once
// Wi-Fi hotspot + web page, for phones without the Android app (iPhones).
//
// The node makes an open hotspot "AfetNet-XXXX" at 192.168.4.1. A tiny DNS
// server answers every name with 192.168.4.1 and unknown pages redirect to
// the chat page, so most phones pop the page up by themselves after joining
// ("captive portal").
//
// The page uses the same command lines as the Bluetooth app:
//   GET  /state  -> the STATE lines (status, nodes, ACKs, history)
//   POST /cmd    -> body is one command line, e.g. "SEND|*|Merhaba"

#include <WiFi.h>
#include <WebServer.h>
#include <DNSServer.h>
#include "page.h"

WebServer web(80);
DNSServer dns;

void startWifi() {
  WiFi.mode(WIFI_AP);
  if (!WiFi.softAP(("AfetNet-" + String(myId)).c_str())) {
    Serial.println("Wi-Fi hotspot failed");
    return;
  }
  dns.start(53, "*", WiFi.softAPIP());

  web.on("/", HTTP_GET, []() { web.send_P(200, "text/html; charset=utf-8", page); });

  web.on("/state", HTTP_GET, []() {
    web.sendHeader("Cache-Control", "no-store");
    web.send(200, "text/plain; charset=utf-8", stateLines());
  });

  web.on("/cmd", HTTP_POST, []() {
    String line = web.arg("plain");
    if (field(line, 0) == "STATE") {         // keep big replies on /state
      web.send(400, "text/plain", "ERR|Use /state");
      return;
    }
    String reply = runCommand(line, true);
    web.send(reply.startsWith("OK") ? 200 : 400, "text/plain; charset=utf-8", reply);
  });

  // Phones check a "known" page to see if there is internet. Sending them to
  // the chat page makes them show it as a sign-in page.
  web.onNotFound([]() {
    web.sendHeader("Location", "http://192.168.4.1/", true);
    web.send(302, "text/plain", "");
  });

  web.begin();
  Serial.println("Wi-Fi: hotspot AfetNet-" + String(myId) + " at 192.168.4.1");
}

void serviceWifi() {
  dns.processNextRequest();
  web.handleClient();
}

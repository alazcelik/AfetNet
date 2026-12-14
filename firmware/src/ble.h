#pragma once
// Bluetooth Low Energy link to the AfetNet Android app.
//
// The node shows up as "AfetNet-XXXX" with our own service (UUIDs in
// config.h). Text flows like a serial cable, one line at a time:
//   phone -> node: write command lines to RX, each ending in '\n'
//   node -> phone: notifications on TX, each line ending in '\n'
// One BLE packet carries only ~20-240 bytes, so a long line can arrive in
// several pieces; both sides collect bytes until they see '\n'.
//
// BLE callbacks run in the Bluetooth task, not in loop(). They only queue
// the text; loop() does the real work, so the radio is never used from two
// places at once.

#include <NimBLEDevice.h>

NimBLECharacteristic *txChar = nullptr;
volatile bool phoneConnected = false;
volatile uint16_t phoneMtu = 23;           // BLE packet size agreed with the phone
QueueHandle_t phoneInbox;                  // complete command lines from the phone
struct InLine { char text[320]; };
String phoneOutbox;                        // bytes waiting to be sent to the phone
uint32_t lastNotify = 0;

class ServerEvents : public NimBLEServerCallbacks {
  void onConnect(NimBLEServer *s, ble_gap_conn_desc *desc) override {
    phoneConnected = true;
    // Ask for a fast connection so messages and the history arrive quickly.
    s->updateConnParams(desc->conn_handle, 12, 24, 0, 400);
  }
  void onDisconnect(NimBLEServer *s) override {
    phoneConnected = false;
    phoneMtu = 23;
    NimBLEDevice::startAdvertising();      // be findable again
  }
  void onMTUChange(uint16_t mtu, ble_gap_conn_desc *desc) override { phoneMtu = mtu; }
};

class RxEvents : public NimBLECharacteristicCallbacks {
  std::string partial;                     // bytes of a line that isn't finished yet
  void onWrite(NimBLECharacteristic *c) override {
    for (char ch : c->getValue()) {
      if (ch == '\n') {
        InLine in{};
        strncpy(in.text, partial.c_str(), sizeof in.text - 1);
        xQueueSend(phoneInbox, &in, 0);    // if the queue is full, the line is dropped
        partial.clear();
      } else if (ch != '\r' && partial.size() < 319) {
        partial += ch;
      }
    }
  }
};

// Called from anywhere in loop(): queue a line for the phone.
void tellPhone(const String &line) {
  if (!phoneConnected) return;
  if (phoneOutbox.length() > 8000) return; // phone not keeping up: drop rather than run out of memory
  phoneOutbox += line;
  if (!line.endsWith("\n")) phoneOutbox += "\n";
}

void startBluetooth() {
  phoneInbox = xQueueCreate(8, sizeof(InLine));
  NimBLEDevice::init(("AfetNet-" + String(myId)).c_str());
  NimBLEDevice::setMTU(247);
  NimBLEServer *server = NimBLEDevice::createServer();
  server->setCallbacks(new ServerEvents());

  NimBLEService *service = server->createService(BLE_SERVICE_UUID);
  NimBLECharacteristic *rx = service->createCharacteristic(
      BLE_RX_UUID, NIMBLE_PROPERTY::WRITE | NIMBLE_PROPERTY::WRITE_NR);
  rx->setCallbacks(new RxEvents());
  txChar = service->createCharacteristic(BLE_TX_UUID, NIMBLE_PROPERTY::NOTIFY);
  service->start();

  NimBLEAdvertising *adv = NimBLEDevice::getAdvertising();
  adv->addServiceUUID(BLE_SERVICE_UUID);   // the app looks for this
  adv->setScanResponse(true);              // the name goes in the scan response (no room left)
  adv->start();
  Serial.println("Bluetooth: advertising as AfetNet-" + String(myId));
}

// Called every loop(): run queued commands, send queued text in pieces.
void serviceBluetooth() {
  InLine in;
  while (xQueueReceive(phoneInbox, &in, 0) == pdTRUE) {
    String reply = runCommand(String(in.text));
    tellPhone(reply);
  }
  if (!phoneConnected) { phoneOutbox = ""; return; }
  // One piece every 8 ms is gentle enough that no notification gets lost.
  if (phoneOutbox.length() && millis() - lastNotify >= 8) {
    size_t piece = min<size_t>(phoneMtu - 3, 200);
    piece = min<size_t>(piece, phoneOutbox.length());
    txChar->notify((const uint8_t *)phoneOutbox.c_str(), piece);
    phoneOutbox.remove(0, piece);
    lastNotify = millis();
  }
}

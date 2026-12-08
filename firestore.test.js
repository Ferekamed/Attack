const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write vehicles or quotes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vehicles").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("quotes").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vehicles")
      .doc("veh_1")
      .set({
        userId: ALICE_UID,
        vin: "WVWZZZ1KZAW123456",
        make: "Volkswagen",
        model: "Golf",
        modelYear: "2010",
        engineInfo: "1.6 TDI 105 HP",
        fuelType: "Dizel",
        transmission: "7 İleri DSG",
        bodyClass: "Hatchback",
        plantCountry: "Almanya",
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Authenticated owner: valid vehicle create, update, list, delete succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vehicles")
      .doc("WVWZZZ1KZAW123456")
      .set({
        userId: ALICE_UID,
        vin: "WVWZZZ1KZAW123456",
        make: "Volkswagen",
        model: "Golf",
        modelYear: "2010",
        engineInfo: "1.6 TDI",
        fuelType: "Dizel",
        transmission: "DSG",
        bodyClass: "Hatchback",
        plantCountry: "Almanya",
        plateNumber: "34 ABC 123",
        createdAt: created,
        updatedAt: created,
      })
  );

  // List works even on owner subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").get()
  );

  // Partial update of plateNumber & notes succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vehicles")
      .doc("WVWZZZ1KZAW123456")
      .update({
        plateNumber: "34 XYZ 999",
        notes: "Periyodik bakım",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject ghost field / @DocumentId 'id' / future timestamp / invalid VIN
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vehicles")
      .doc("veh_bad_id")
      .set({
        id: "veh_bad_id",
        userId: ALICE_UID,
        vin: "WVWZZZ1KZAW123456",
        make: "Volkswagen",
        model: "Golf",
        modelYear: "2010",
        engineInfo: "1.6 TDI",
        fuelType: "Dizel",
        transmission: "DSG",
        bodyClass: "Hatchback",
        plantCountry: "Almanya",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vehicles")
      .doc("veh_future")
      .set({
        userId: ALICE_UID,
        vin: "WVWZZZ1KZAW123456",
        make: "Volkswagen",
        model: "Golf",
        modelYear: "2010",
        engineInfo: "1.6 TDI",
        fuelType: "Dizel",
        transmission: "DSG",
        bodyClass: "Hatchback",
        plantCountry: "Almanya",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vehicles")
      .doc("WVWZZZ1KZAW123456")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's vehicles or quotes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("quote_1")
      .set({
        userId: ALICE_UID,
        customerName: "Ahmet Yılmaz",
        vin: "WVWZZZ1KZAW123456",
        vehicleTitle: "2010 Volkswagen Golf",
        status: "DRAFT",
        marginPercent: 20,
        totalNetTry: 2450.0,
        totalWithMarginTry: 2940.0,
        itemCount: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quotes").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("quote_1")
      .update({
        customerName: "Hijacked",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Quote terminal state locking & quote line items subcollection rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create quote (must start as DRAFT)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("quote_direct_approved")
      .set({
        userId: ALICE_UID,
        customerName: "Mehmet Demir",
        vin: "WVWZZZ1KZAW123456",
        vehicleTitle: "2010 Volkswagen Golf",
        status: "APPROVED",
        marginPercent: 20,
        totalNetTry: 1000.0,
        totalWithMarginTry: 1200.0,
        itemCount: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("quote_2")
      .set({
        userId: ALICE_UID,
        customerName: "Mehmet Demir",
        customerPhone: "0532 111 22 33",
        vin: "WVWZZZ1KZAW123456",
        vehicleTitle: "2010 Volkswagen Golf",
        status: "DRAFT",
        marginPercent: 25,
        totalNetTry: 1000.0,
        totalWithMarginTry: 1250.0,
        itemCount: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Add quote item
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("quote_2")
      .collection("items")
      .doc("item_1")
      .set({
        userId: ALICE_UID,
        oemCode: "1K0698151F",
        partName: "Ön Fren Balata Takımı",
        brand: "Bosch",
        quantity: 1,
        unitPriceTry: 1000.0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Approve quote
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("quote_2")
      .update({
        status: "APPROVED",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Terminal state: APPROVED quote cannot be modified further
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("quote_2")
      .update({
        marginPercent: 50,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

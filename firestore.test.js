const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_faraz";
const ADMIN_EMAIL = "Faraazkhan7755@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function validProductPayload(now) {
  return {
    name: "Tailored Linen Kurta",
    description: "Breathable pure linen kurta with mandarin collar.",
    category: "MEN",
    subCategory: "Kurtas",
    price: 1499,
    originalPrice: 1999,
    sizes: ["S", "M", "L", "XL"],
    colors: ["Ivory", "Obsidian Black"],
    stock: 20,
    imageUrl: "drawable://img_cat_men",
    featured: true,
    active: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validOrderPayload(uid, now) {
  return {
    userId: uid,
    customerName: "Alice Customer",
    customerPhone: "9876543210",
    deliveryAddress: "Flat 4B, Heritage Residency, Main Market",
    pinCode: "400001",
    distanceKm: 3.2,
    items: [
      {
        productId: "prod_1",
        productName: "Tailored Linen Kurta",
        size: "M",
        color: "Ivory",
        quantity: 1,
        unitPrice: 1499,
        imageUrl: "drawable://img_cat_men",
      },
    ],
    subtotal: 1499,
    deliveryFee: 0,
    discountAmount: 150,
    couponCode: "FARAZ10",
    totalAmount: 1349,
    paymentMethod: "COD",
    paymentStatus: "PENDING_COD",
    status: "PLACED",
    estimatedDelivery: "35 - 45 mins",
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Unauthenticated user: denied all catalog, user, and order access", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Catalog & Admin RBAC: verified admin manages products, coupons, config; customers read only", async () => {
  const now = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Spoofed unverified email cannot create product
  await assertFails(spoofDb.collection("products").doc("prod_1").set(validProductPayload(now)));
  // Customer cannot create product
  await assertFails(aliceDb.collection("products").doc("prod_1").set(validProductPayload(now)));
  // Admin creates product cleanly (no @DocumentId `id` field)
  await assertSucceeds(adminDb.collection("products").doc("prod_1").set(validProductPayload(now)));
  // Reject @DocumentId `id` key in product write
  await assertFails(adminDb.collection("products").doc("prod_2").set({ id: "prod_2", ...validProductPayload(now) }));

  // Admin partial update succeeds, createdAt mutation fails
  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").update({
      price: 1399,
      stock: 18,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    adminDb.collection("products").doc("prod_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer can list products & coupons
  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(aliceDb.collection("coupons").get());
});

test("Customer profile, wishlist, and cart isolation", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      phoneNumber: "9876543210",
      addressLine: "12 MG Road",
      landmark: "Near Clock Tower",
      pinCode: "400001",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or modify Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Alice can write & list her wishlist and cart
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "Tailored Linen Kurta",
      price: 1499,
      imageUrl: "drawable://img_cat_men",
      category: "MEN",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("prod_1_M_Ivory").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "Tailored Linen Kurta",
      price: 1499,
      imageUrl: "drawable://img_cat_men",
      selectedSize: "M",
      selectedColor: "Ivory",
      quantity: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
});

test("Orders: owner creates PLACED order, filtered query works, unfiltered fails for non-admin, admin updates status", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = adminContext().firestore();

  // Customer cannot create order pre-marked DELIVERED or for another user
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad").set({
      ...validOrderPayload(ALICE_UID, now),
      status: "DELIVERED",
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_spoof").set(validOrderPayload(BOB_UID, now))
  );

  // Valid customer order create
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set(validOrderPayload(ALICE_UID, now))
  );

  // Filtered query matches rule; unfiltered fails for customer
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());

  // Customer cannot set order status to ACCEPTED
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can list all orders and advance status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer cannot cancel after ACCEPTED
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

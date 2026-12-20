const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_nbstudio";
const ADMIN_EMAIL = "nbstudio990@gmail.com";
const BUYER_UID = "buyer_alice";
const SELLER_UID = "seller_bob";
const OTHER_UID = "user_charlie";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedSpoofAdminCtx() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("active", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(BUYER_UID).get());
  await assertFails(unauthDb.collection("orders").where("buyerId", "==", BUYER_UID).get());
});

test("Email spoofing test: unverified email claiming admin email is denied admin actions", async () => {
  const spoofDb = unverifiedSpoofAdminCtx().firestore();
  const ts = pastDate();

  // Cannot create profile with ADMIN role or APPROVED sellerStatus
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Spoofer",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      sellerStatus: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot list all users
  await assertFails(spoofDb.collection("users").get());
});

test("Public user profile creation, PII isolation, and seller request workflow", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = adminCtx().firestore();
  const ts = pastDate(5000);

  // Cannot self-assign SELLER or APPROVED on create
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).set({
      userId: BUYER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "SELLER",
      sellerStatus: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid USER create succeeds
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set({
      userId: BUYER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      sellerStatus: "NONE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // PII isolation: Charlie cannot read Alice's profile
  await assertFails(otherDb.collection("users").doc(BUYER_UID).get());

  // Alice can submit a PENDING seller request
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).update({
      sellerStatus: "PENDING",
      storeName: "Alice Craft Studio",
      sellerNote: "Selling handmade ceramics",
      updatedAt: pastDate(1000),
    })
  );

  // Alice CANNOT approve herself
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).update({
      sellerStatus: "APPROVED",
      role: "SELLER",
      updatedAt: pastDate(500),
    })
  );

  // Admin CAN approve Alice
  await assertSucceeds(
    adminDb.collection("users").doc(BUYER_UID).update({
      role: "SELLER",
      sellerStatus: "APPROVED",
      updatedAt: pastDate(300),
    })
  );

  // Admin can list all users
  await assertSucceeds(adminDb.collection("users").get());
  // Non-admin unfiltered list fails
  await assertFails(otherDb.collection("users").get());
});

test("Only Admin-approved Sellers (or Admin) can create and manage products; public users can only browse active products", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("users").doc(BUYER_UID).set({
      userId: BUYER_UID,
      displayName: "Alice Buyer",
      email: "alice@example.com",
      role: "USER",
      sellerStatus: "NONE",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(SELLER_UID).set({
      userId: SELLER_UID,
      displayName: "Bob Seller",
      email: "bob@example.com",
      role: "SELLER",
      sellerStatus: "APPROVED",
      storeName: "Bob Tech",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const ts = pastDate(2000);

  // Unapproved buyer CANNOT create product
  await assertFails(
    buyerDb.collection("products").doc("prod_unauth").set({
      sellerId: BUYER_UID,
      sellerName: "Fake Store",
      title: "Hack Phone",
      description: "Should be blocked by seller approval gate",
      category: "Electronics",
      price: 199.0,
      stock: 10,
      imageKey: "electronics",
      active: true,
      rating: 4.5,
      reviewCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Approved seller CAN create product
  await assertSucceeds(
    sellerDb.collection("products").doc("prod_1").set({
      sellerId: SELLER_UID,
      sellerName: "Bob Tech",
      title: "Studio Wireless Headphones",
      description: "Warm acoustic profile with active noise cancellation.",
      category: "Electronics",
      price: 149.0,
      originalPrice: 199.0,
      stock: 12,
      imageKey: "electronics",
      active: true,
      rating: 4.8,
      reviewCount: 24,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Shadow update test: extra ghost field rejected
  await assertFails(
    sellerDb.collection("products").doc("prod_2").set({
      id: "prod_2",
      sellerId: SELLER_UID,
      sellerName: "Bob Tech",
      title: "Ghost Field Item",
      description: "Testing @DocumentId id field rejection",
      category: "Electronics",
      price: 49.0,
      stock: 5,
      imageKey: "electronics",
      active: true,
      rating: 4.0,
      reviewCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Public buyer filtered query for active products succeeds
  await assertSucceeds(buyerDb.collection("products").where("active", "==", true).get());
  // Public buyer unfiltered query on products fails (rules are not filters)
  await assertFails(buyerDb.collection("products").get());
  // Seller filtered query for own products succeeds
  await assertSucceeds(sellerDb.collection("products").where("sellerId", "==", SELLER_UID).get());
});

test("Cart operations and Order lifecycle with terminal state lock", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(SELLER_UID).set({
      userId: SELLER_UID,
      displayName: "Bob Seller",
      email: "bob@example.com",
      role: "SELLER",
      sellerStatus: "APPROVED",
      storeName: "Bob Tech",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("products").doc("prod_1").set({
      sellerId: SELLER_UID,
      sellerName: "Bob Tech",
      title: "Ceramic Pour Over",
      description: "Handcrafted coffee dripper for daily brew.",
      category: "Home",
      price: 42.0,
      stock: 8,
      imageKey: "home",
      active: true,
      rating: 4.9,
      reviewCount: 15,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Buyer adds item to cart
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).collection("cart").doc("prod_1").set({
      productId: "prod_1",
      sellerId: SELLER_UID,
      sellerName: "Bob Tech",
      title: "Ceramic Pour Over",
      price: 42.0,
      imageKey: "home",
      quantity: 2,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Other user cannot read buyer's cart
  await assertFails(otherDb.collection("users").doc(BUYER_UID).collection("cart").get());

  // Buyer creates order
  await assertSucceeds(
    buyerDb.collection("orders").doc("order_1").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "9876543210",
      shippingAddress: "42 Market Lane, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "Bob Tech",
      items: [
        {
          productId: "prod_1",
          title: "Ceramic Pour Over",
          price: 42.0,
          quantity: 2,
          imageKey: "home",
        },
      ],
      totalAmount: 84.0,
      status: "PLACED",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Other user cannot read or list Alice's order
  await assertFails(otherDb.collection("orders").doc("order_1").get());
  await assertFails(otherDb.collection("orders").where("buyerId", "==", BUYER_UID).get());

  // Buyer query & Seller query succeed
  await assertSucceeds(buyerDb.collection("orders").where("buyerId", "==", BUYER_UID).get());
  await assertSucceeds(sellerDb.collection("orders").where("sellerId", "==", SELLER_UID).get());

  // Seller confirms and delivers order
  await assertSucceeds(
    sellerDb.collection("orders").doc("order_1").update({
      status: "CONFIRMED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    sellerDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: Seller cannot mutate DELIVERED order back
  await assertFails(
    sellerDb.collection("orders").doc("order_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(200),
    })
  );
});

test("Admin-controlled openSellerMode lets any user sell when enabled, and blocks non-admins from changing it", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const adminDb = adminCtx().firestore();
  const ts = pastDate(2000);

  // Non-admin cannot modify marketplace settings
  await assertFails(
    buyerDb.collection("settings").doc("marketplace").set({
      openSellerMode: true,
      updatedAt: ts,
    })
  );

  // Admin enables openSellerMode
  await assertSucceeds(
    adminDb.collection("settings").doc("marketplace").set({
      openSellerMode: true,
      updatedAt: ts,
    })
  );

  // Any signed-in user can read marketplace settings
  await assertSucceeds(buyerDb.collection("settings").doc("marketplace").get());

  // Now buyer without individual approval can publish a product
  await assertSucceeds(
    buyerDb.collection("products").doc("open_prod_1").set({
      sellerId: BUYER_UID,
      sellerName: "Alice Pop-Up",
      title: "Handmade Clay Mug",
      description: "Wheel-thrown stoneware mug with warm glaze.",
      category: "Home",
      price: 599.0,
      stock: 5,
      imageKey: "home",
      active: true,
      rating: 4.8,
      reviewCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Seller can update own sellerPhotoUrl and publish products with custom photo and full specifications", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const createdTs = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(SELLER_UID).set({
      userId: SELLER_UID,
      displayName: "Bob Seller",
      email: "bob@example.com",
      role: "SELLER",
      sellerStatus: "APPROVED",
      storeName: "Bob Tech",
      createdAt: createdTs,
      updatedAt: createdTs,
    });
  });

  const samplePhotoDataUri = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/";

  // Seller updates their own store photo, store name, and bio
  await assertSucceeds(
    sellerDb.collection("users").doc(SELLER_UID).update({
      storeName: "Bob Craft Studio",
      sellerNote: "Direct artisan goods",
      sellerPhotoUrl: samplePhotoDataUri,
      updatedAt: pastDate(1000),
    })
  );

  // Seller cannot escalate own role while updating store photo
  await assertFails(
    sellerDb.collection("users").doc(SELLER_UID).update({
      role: "ADMIN",
      sellerPhotoUrl: samplePhotoDataUri,
      updatedAt: pastDate(500),
    })
  );

  // Seller creates a product with custom photo and complete product details
  await assertSucceeds(
    sellerDb.collection("products").doc("full_detail_prod").set({
      sellerId: SELLER_UID,
      sellerName: "Bob Craft Studio",
      sellerPhotoUrl: samplePhotoDataUri,
      title: "Handcrafted Brass Lamp",
      brand: "Artisan Brass",
      unitOrSize: "12 Inch · Warm White",
      condition: "Handmade",
      highlights: "Solid brass body\nBraided fabric cord\n1-Year warranty",
      deliveryInfo: "Ships within 24 hrs · Free Delivery",
      description: "Warm vintage-inspired brass table lamp crafted for bedside tables and desks.",
      category: "Home",
      price: 1899.0,
      originalPrice: 2499.0,
      stock: 10,
      imageKey: "url",
      imageUrl: samplePhotoDataUri,
      galleryImages: [
        { label: "Front", url: samplePhotoDataUri },
        { label: "Back", url: samplePhotoDataUri },
        { label: "Left", url: samplePhotoDataUri },
        { label: "Right", url: samplePhotoDataUri },
      ],
      active: true,
      rating: 4.9,
      reviewCount: 5,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Public user can save verified mobile 1, alternate mobile 2, and full address, and place direct order with both phones", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const createdTs = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BUYER_UID).set({
      userId: BUYER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      sellerStatus: "NONE",
      createdAt: createdTs,
      updatedAt: createdTs,
    });
  });

  // Owner updates dual mobile numbers + verification + complete address + map coordinates
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).update({
      displayName: "Alice Sharma",
      primaryPhone: "+919876543210",
      primaryPhoneVerified: true,
      secondaryPhone: "+919123456789",
      addressLine: "Flat 402, Lotus Enclave, MG Road",
      addressLandmark: "Near City Mall",
      addressCity: "Jaipur",
      addressState: "Rajasthan",
      addressPincode: "302001",
      latitude: 26.9124,
      longitude: 75.7873,
      locationLabel: "MG Road, Jaipur, Rajasthan",
      customerProfileCompleted: true,
      updatedAt: pastDate(1000),
    })
  );

  // Out-of-bounds latitude is rejected
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).update({
      latitude: 145.0,
      longitude: 75.7873,
      updatedAt: pastDate(800),
    })
  );

  // Buyer places direct Order Now with both primary & secondary mobile numbers + map pin
  await assertSucceeds(
    buyerDb.collection("orders").doc("direct_order_1").set({
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      buyerSecondaryPhone: "+919123456789",
      shippingAddress: "Flat 402, Lotus Enclave, MG Road, Near City Mall, Jaipur, Rajasthan, PIN 302001",
      latitude: 26.9124,
      longitude: 75.7873,
      sellerId: SELLER_UID,
      sellerName: "Bob Craft Studio",
      items: [
        {
          productId: "full_detail_prod",
          title: "Handcrafted Brass Lamp",
          price: 1899.0,
          quantity: 1,
          imageKey: "home",
        },
      ],
      totalAmount: 1899.0,
      status: "PLACED",
      deliveryQrCode: "BZR-482910",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Delivery boy application, admin approval, claim order, and QR delivery completion", async () => {
  const DRIVER_UID = "driver_ravi";
  const createdTs = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      displayName: "Ravi Kumar",
      email: "ravi@example.com",
      role: "USER",
      sellerStatus: "NONE",
      deliveryStatus: "NONE",
      createdAt: createdTs,
      updatedAt: createdTs,
    });
    await db.collection("orders").doc("shipped_order_1").set({
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      shippingAddress: "42 Market Lane, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "Bob Craft Studio",
      items: [
        {
          productId: "full_detail_prod",
          title: "Handcrafted Brass Lamp",
          price: 1899.0,
          quantity: 1,
          imageKey: "home",
        },
      ],
      totalAmount: 1899.0,
      status: "SHIPPED",
      deliveryQrCode: "BZR-739201",
      createdAt: createdTs,
      updatedAt: createdTs,
    });
  });

  const driverDb = testEnv.authenticatedContext(DRIVER_UID, {
    email: "ravi@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = adminCtx().firestore();

  // Unapproved driver CANNOT list shipped orders or claim deliveries
  await assertFails(
    driverDb.collection("orders").where("status", "in", ["SHIPPED", "OUT_FOR_DELIVERY"]).get()
  );
  await assertFails(
    driverDb.collection("orders").doc("shipped_order_1").update({
      status: "OUT_FOR_DELIVERY",
      deliveryBoyId: DRIVER_UID,
      deliveryBoyName: "Ravi Kumar",
      updatedAt: pastDate(500),
    })
  );

  // Driver submits PENDING delivery partner application
  await assertSucceeds(
    driverDb.collection("users").doc(DRIVER_UID).update({
      deliveryStatus: "PENDING",
      deliveryVehicle: "Bike RJ-14-AB-1234",
      deliveryPhone: "+919988776655",
      updatedAt: pastDate(1000),
    })
  );

  // Driver CANNOT self-approve
  await assertFails(
    driverDb.collection("users").doc(DRIVER_UID).update({
      deliveryStatus: "APPROVED",
      updatedAt: pastDate(800),
    })
  );

  // Admin approves driver
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      deliveryStatus: "APPROVED",
      updatedAt: pastDate(700),
    })
  );

  // Approved driver CAN query shipped / out for delivery orders
  await assertSucceeds(
    driverDb.collection("orders").where("status", "in", ["SHIPPED", "OUT_FOR_DELIVERY"]).get()
  );

  // Approved driver accepts pickup -> OUT_FOR_DELIVERY
  await assertSucceeds(
    driverDb.collection("orders").doc("shipped_order_1").update({
      status: "OUT_FOR_DELIVERY",
      deliveryBoyId: DRIVER_UID,
      deliveryBoyName: "Ravi Kumar",
      deliveryBoyPhone: "+919988776655",
      updatedAt: pastDate(500),
    })
  );

  // Driver can query own assigned deliveries
  await assertSucceeds(
    driverDb.collection("orders").where("deliveryBoyId", "==", DRIVER_UID).get()
  );

  // Unrelated user STILL cannot claim or complete Ravi's order
  await assertFails(
    otherDb.collection("orders").doc("shipped_order_1").update({
      status: "DELIVERED",
      deliveryBoyId: OTHER_UID,
      deliveredAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Approved driver completes QR-verified doorstep delivery -> DELIVERED
  await assertSucceeds(
    driverDb.collection("orders").doc("shipped_order_1").update({
      status: "DELIVERED",
      deliveryBoyId: DRIVER_UID,
      deliveryBoyName: "Ravi Kumar",
      deliveryBoyPhone: "+919988776655",
      deliveredAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Terminal state lock: driver cannot alter DELIVERED order afterwards
  await assertFails(
    driverDb.collection("orders").doc("shipped_order_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(100),
    })
  );
});

test("Automatic bills & parcel labels sync to Seller and Admin while isolating other users", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(SELLER_UID).set({
      userId: SELLER_UID,
      displayName: "Bob Seller",
      email: "bob@example.com",
      role: "SELLER",
      sellerStatus: "APPROVED",
      storeName: "Bob Craft Studio",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = adminCtx().firestore();

  const items = [
    {
      productId: "full_detail_prod",
      title: "Handcrafted Brass Lamp",
      price: 1899.0,
      quantity: 1,
      imageKey: "home",
    },
  ];

  // Buyer atomically creates order with bill fields and matching /bills/{orderId} document
  await assertSucceeds(
    buyerDb.collection("orders").doc("bill_order_1").set({
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      buyerSecondaryPhone: "+919123456789",
      shippingAddress: "42 Market Lane, Jaipur, PIN 302001",
      sellerId: SELLER_UID,
      sellerName: "Bob Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "PLACED",
      billNumber: "INV-BZR-482910",
      subtotalAmount: 1695.54,
      gstAmount: 203.46,
      labelPrinted: false,
      deliveryQrCode: "BZR-482910",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  await assertSucceeds(
    buyerDb.collection("bills").doc("bill_order_1").set({
      billNumber: "INV-BZR-482910",
      orderId: "bill_order_1",
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      buyerSecondaryPhone: "+919123456789",
      shippingAddress: "42 Market Lane, Jaipur, PIN 302001",
      sellerId: SELLER_UID,
      sellerName: "Bob Craft Studio",
      items,
      taxableAmount: 1695.54,
      gstAmount: 203.46,
      shippingFee: 0.0,
      totalAmount: 1899.0,
      deliveryQrCode: "BZR-482910",
      orderStatus: "PLACED",
      labelPrinted: false,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Unrelated user CANNOT read or list another user's bill
  await assertFails(otherDb.collection("bills").doc("bill_order_1").get());
  await assertFails(otherDb.collection("bills").where("sellerId", "==", SELLER_UID).get());

  // Seller and Admin CAN read/list bills
  await assertSucceeds(sellerDb.collection("bills").where("sellerId", "==", SELLER_UID).get());
  await assertSucceeds(adminDb.collection("bills").get());

  // Seller CAN mark box sticker label as printed and advance status
  await assertSucceeds(
    sellerDb.collection("bills").doc("bill_order_1").update({
      labelPrinted: true,
      printedBy: "Bob Craft Studio",
      orderStatus: "CONFIRMED",
      updatedAt: pastDate(500),
    })
  );

  // Seller CANNOT tamper with bill totalAmount or billNumber
  await assertFails(
    sellerDb.collection("bills").doc("bill_order_1").update({
      totalAmount: 99999.0,
      updatedAt: pastDate(200),
    })
  );
});

test("Buyer can cancel with reason in PLACED/CONFIRMED, is blocked once SHIPPED, and can request or cancel Return after DELIVERED", async () => {
  const ts = pastDate(10000);
  const items = [
    {
      productId: "full_detail_prod",
      title: "Handcrafted Brass Lamp",
      price: 1899.0,
      quantity: 1,
      imageKey: "home",
    },
  ];
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(SELLER_UID).set({
      userId: SELLER_UID,
      displayName: "Bob Seller",
      email: "bob@example.com",
      role: "SELLER",
      sellerStatus: "APPROVED",
      storeName: "NB Craft Studio",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("cancel_order").set({
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      shippingAddress: "42 Market Lane, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "CONFIRMED",
      billNumber: "INV-NB-100001",
      deliveryQrCode: "NB-100001",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("bills").doc("cancel_order").set({
      billNumber: "INV-NB-100001",
      orderId: "cancel_order",
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      shippingAddress: "42 Market Lane, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      taxableAmount: 1695.54,
      gstAmount: 203.46,
      shippingFee: 0.0,
      totalAmount: 1899.0,
      deliveryQrCode: "NB-100001",
      orderStatus: "CONFIRMED",
      labelPrinted: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("shipped_order").set({
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      shippingAddress: "42 Market Lane, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "SHIPPED",
      billNumber: "INV-NB-100002",
      deliveryQrCode: "NB-100002",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("delivered_order").set({
      buyerId: BUYER_UID,
      buyerName: "Alice Sharma",
      buyerPhone: "+919876543210",
      shippingAddress: "42 Market Lane, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "DELIVERED",
      billNumber: "INV-NB-100003",
      deliveryQrCode: "NB-100003",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const adminDb = adminCtx().firestore();

  // Buyer CANNOT cancel CONFIRMED order without providing cancelReason
  await assertFails(
    buyerDb.collection("orders").doc("cancel_order").update({
      status: "CANCELLED",
      updatedAt: pastDate(500),
    })
  );

  // Buyer CAN cancel CONFIRMED order WITH reason + sync bill
  await assertSucceeds(
    buyerDb.collection("orders").doc("cancel_order").update({
      status: "CANCELLED",
      cancelReason: "Ordered wrong size, reordering right variant",
      cancelledBy: "BUYER",
      cancelledAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    buyerDb.collection("bills").doc("cancel_order").update({
      orderStatus: "CANCELLED",
      cancelReason: "Ordered wrong size, reordering right variant",
      updatedAt: pastDate(500),
    })
  );

  // Buyer CANNOT cancel once SHIPPED
  await assertFails(
    buyerDb.collection("orders").doc("shipped_order").update({
      status: "CANCELLED",
      cancelReason: "Too late cancel attempt",
      cancelledBy: "BUYER",
      cancelledAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );

  // Buyer CAN request Return after DELIVERED
  await assertSucceeds(
    buyerDb.collection("orders").doc("delivered_order").update({
      status: "RETURN_REQUESTED",
      returnReason: "Product damaged during transit",
      returnType: "Refund",
      returnRequestedAt: pastDate(300),
      updatedAt: pastDate(300),
    })
  );

  // Buyer CAN cancel Return request while still RETURN_REQUESTED -> back to DELIVERED
  await assertSucceeds(
    buyerDb.collection("orders").doc("delivered_order").update({
      status: "DELIVERED",
      updatedAt: pastDate(200),
    })
  );

  // Re-submit Return request and Admin approves -> RETURN_APPROVED -> RETURNED
  await assertSucceeds(
    buyerDb.collection("orders").doc("delivered_order").update({
      status: "RETURN_REQUESTED",
      returnReason: "Color mismatch with photo",
      returnType: "Replacement",
      returnRequestedAt: pastDate(150),
      updatedAt: pastDate(150),
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("delivered_order").update({
      status: "RETURN_APPROVED",
      adminNote: "Replacement pickup scheduled tomorrow",
      updatedAt: pastDate(100),
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("delivered_order").update({
      status: "RETURNED",
      adminNote: "Replacement delivered and return closed",
      updatedAt: pastDate(50),
    })
  );
});

test("Helpline tickets and live messages isolate users while enabling Admin replies", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = adminCtx().firestore();
  const ts = pastDate(2000);

  // Buyer creates ticket + initial message in a batch
  const batch = buyerDb.batch();
  const ticketRef = buyerDb.collection("helpline_tickets").doc("ticket_1");
  const msgRef = ticketRef.collection("messages").doc("msg_1");
  batch.set(ticketRef, {
    userId: BUYER_UID,
    userName: "Alice Sharma",
    userEmail: "alice@example.com",
    userPhone: "+919876543210",
    orderId: "order_1",
    billNumber: "INV-NB-100001",
    subject: "Delivery ETA question",
    status: "OPEN",
    lastMessage: "Hi NB Shop support, please share dispatch update.",
    lastSenderRole: "USER",
    unreadByAdmin: true,
    unreadByUser: false,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(msgRef, {
    ticketId: "ticket_1",
    ticketOwnerId: BUYER_UID,
    senderId: BUYER_UID,
    senderName: "Alice Sharma",
    senderRole: "USER",
    message: "Hi NB Shop support, please share dispatch update.",
    createdAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Unrelated user CANNOT read buyer's ticket or messages
  await assertFails(otherDb.collection("helpline_tickets").doc("ticket_1").get());
  await assertFails(otherDb.collection("helpline_tickets").where("userId", "==", BUYER_UID).get());
  await assertFails(
    otherDb.collection("helpline_tickets").doc("ticket_1").collection("messages").get()
  );

  // Buyer CANNOT spoof ADMIN role in message
  await assertFails(
    buyerDb.collection("helpline_tickets").doc("ticket_1").collection("messages").doc("spoof_msg").set({
      ticketId: "ticket_1",
      ticketOwnerId: BUYER_UID,
      senderId: BUYER_UID,
      senderName: "NB Admin",
      senderRole: "ADMIN",
      message: "Fake admin reply",
      createdAt: pastDate(1000),
    })
  );

  // Buyer & Admin CAN list their scoped views
  await assertSucceeds(buyerDb.collection("helpline_tickets").where("userId", "==", BUYER_UID).get());
  await assertSucceeds(
    buyerDb.collection("helpline_tickets").doc("ticket_1").collection("messages")
      .where("ticketOwnerId", "==", BUYER_UID).get()
  );
  await assertSucceeds(adminDb.collection("helpline_tickets").get());
  await assertSucceeds(adminDb.collection("helpline_tickets").doc("ticket_1").collection("messages").get());

  // Admin replies & moves status to IN_PROGRESS
  await assertSucceeds(
    adminDb.collection("helpline_tickets").doc("ticket_1").collection("messages").doc("msg_2").set({
      ticketId: "ticket_1",
      ticketOwnerId: BUYER_UID,
      senderId: ADMIN_UID,
      senderName: "NB Shop Admin",
      senderRole: "ADMIN",
      message: "Your parcel ships today at 5 PM.",
      createdAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("helpline_tickets").doc("ticket_1").update({
      status: "IN_PROGRESS",
      lastMessage: "Your parcel ships today at 5 PM.",
      lastSenderRole: "ADMIN",
      unreadByAdmin: false,
      unreadByUser: true,
      updatedAt: pastDate(500),
    })
  );

  // Buyer marks reply read
  await assertSucceeds(
    buyerDb.collection("helpline_tickets").doc("ticket_1").update({
      unreadByUser: false,
      updatedAt: pastDate(200),
    })
  );
});

test("Admin payment controls enforce COD limits, Online UPI verification, and prevent buyer/delivery payment spoofing", async () => {
  const adminDb = adminCtx().firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const deliveryUid = "delivery_raj";
  const deliveryDb = testEnv.authenticatedContext(deliveryUid, {
    email: "raj@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  // Seed approved delivery boy profile
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(deliveryUid).set({
      userId: deliveryUid,
      displayName: "Raj Courier",
      email: "raj@example.com",
      role: "USER",
      sellerStatus: "NONE",
      deliveryStatus: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Non-admin CANNOT modify marketplace payment settings
  await assertFails(
    buyerDb.collection("settings").doc("marketplace").set({
      openSellerMode: false,
      codEnabled: false,
      onlinePaymentEnabled: true,
      updatedAt: ts,
    })
  );

  // Admin configures strict COD (min ₹500, max ₹2000, ₹30 COD fee) & Online UPI (5% discount)
  await assertSucceeds(
    adminDb.collection("settings").doc("marketplace").set({
      openSellerMode: false,
      openDeliveryMode: false,
      codEnabled: true,
      onlinePaymentEnabled: true,
      codExtraFee: 30,
      codMinOrderAmount: 500,
      codMaxOrderAmount: 2000,
      onlinePrepaidDiscountPercent: 5,
      merchantUpiId: "nbshop@upi",
      merchantUpiName: "NB Shop Official",
      onlinePaymentNote: "Pay exact total and paste 12-digit UTR.",
      updatedAt: ts,
    })
  );

  const items = [{ productId: "prod_1", title: "Craft Lamp", price: 300.0, quantity: 1, imageKey: "home" }];

  // Buyer CANNOT place COD order below codMinOrderAmount (base 300 < 500)
  await assertFails(
    buyerDb.collection("orders").doc("cod_below_min").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 330.0,
      codFeeAmount: 30.0,
      prepaidDiscountAmount: 0.0,
      status: "PLACED",
      paymentMethod: "COD",
      paymentStatus: "COD_PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer CANNOT spoof PAID status on ONLINE order creation
  await assertFails(
    buyerDb.collection("orders").doc("spoof_paid_online").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 285.0,
      codFeeAmount: 0.0,
      prepaidDiscountAmount: 15.0,
      status: "PLACED",
      paymentMethod: "ONLINE",
      paymentStatus: "PAID",
      paymentReference: "421809561234",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer CANNOT place ONLINE order without UTR paymentReference
  await assertFails(
    buyerDb.collection("orders").doc("missing_utr_online").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 285.0,
      codFeeAmount: 0.0,
      prepaidDiscountAmount: 15.0,
      status: "PLACED",
      paymentMethod: "ONLINE",
      paymentStatus: "ONLINE_PENDING_VERIFY",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer CAN place valid ONLINE order & bill with ONLINE_PENDING_VERIFY + UTR ref
  await assertSucceeds(
    buyerDb.collection("orders").doc("valid_online_1").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 285.0,
      codFeeAmount: 0.0,
      prepaidDiscountAmount: 15.0,
      status: "PLACED",
      billNumber: "INV-NB-200001",
      deliveryQrCode: "NB-200001",
      paymentMethod: "ONLINE",
      paymentStatus: "ONLINE_PENDING_VERIFY",
      paymentReference: "421809561234",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    buyerDb.collection("bills").doc("valid_online_1").set({
      billNumber: "INV-NB-200001",
      orderId: "valid_online_1",
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      taxableAmount: 254.46,
      gstAmount: 30.54,
      shippingFee: 0.0,
      totalAmount: 285.0,
      paymentMethod: "ONLINE",
      paymentStatus: "ONLINE_PENDING_VERIFY",
      paymentReference: "421809561234",
      codFeeAmount: 0.0,
      prepaidDiscountAmount: 15.0,
      deliveryQrCode: "NB-200001",
      orderStatus: "PLACED",
      labelPrinted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin disables COD & checks Buyer COD creation is blocked even within previous limits
  await assertSucceeds(
    adminDb.collection("settings").doc("marketplace").update({
      codEnabled: false,
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    buyerDb.collection("orders").doc("cod_when_disabled").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items: [{ productId: "prod_1", title: "Craft Lamp", price: 1000.0, quantity: 1, imageKey: "home" }],
      totalAmount: 1030.0,
      codFeeAmount: 30.0,
      status: "PLACED",
      paymentMethod: "COD",
      paymentStatus: "COD_PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Buyer & Seller CANNOT self-verify Online payment as PAID
  await assertFails(
    buyerDb.collection("orders").doc("valid_online_1").update({
      paymentStatus: "PAID",
      updatedAt: pastDate(3000),
    })
  );
  await assertFails(
    sellerDb.collection("orders").doc("valid_online_1").update({
      paymentStatus: "PAID",
      updatedAt: pastDate(3000),
    })
  );

  // Admin CAN mark Online order/bill PAID and later REFUNDED
  await assertSucceeds(
    adminDb.collection("orders").doc("valid_online_1").update({
      paymentStatus: "PAID",
      updatedAt: pastDate(2500),
    })
  );
  await assertSucceeds(
    adminDb.collection("bills").doc("valid_online_1").update({
      paymentStatus: "PAID",
      updatedAt: pastDate(2500),
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("valid_online_1").update({
      paymentStatus: "REFUNDED",
      updatedAt: pastDate(2000),
    })
  );

  // Delivery Boy CAN complete COD order and mark COD_COLLECTED, but CANNOT mark ONLINE order COD_COLLECTED
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("orders").doc("cod_shipped").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items: [{ productId: "prod_1", title: "Craft Lamp", price: 900.0, quantity: 1, imageKey: "home" }],
      totalAmount: 930.0,
      codFeeAmount: 30.0,
      status: "SHIPPED",
      paymentMethod: "COD",
      paymentStatus: "COD_PENDING",
      billNumber: "INV-NB-200002",
      deliveryQrCode: "NB-200002",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("bills").doc("cod_shipped").set({
      billNumber: "INV-NB-200002",
      orderId: "cod_shipped",
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items: [{ productId: "prod_1", title: "Craft Lamp", price: 900.0, quantity: 1, imageKey: "home" }],
      taxableAmount: 830.36,
      gstAmount: 99.64,
      shippingFee: 0.0,
      totalAmount: 930.0,
      paymentMethod: "COD",
      paymentStatus: "COD_PENDING",
      codFeeAmount: 30.0,
      deliveryQrCode: "NB-200002",
      orderStatus: "SHIPPED",
      labelPrinted: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("online_shipped").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 285.0,
      status: "SHIPPED",
      paymentMethod: "ONLINE",
      paymentStatus: "PAID",
      paymentReference: "421809569999",
      deliveryQrCode: "NB-200003",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Delivery boy CANNOT set COD_COLLECTED on ONLINE order
  await assertFails(
    deliveryDb.collection("orders").doc("online_shipped").update({
      status: "DELIVERED",
      paymentStatus: "COD_COLLECTED",
      deliveryBoyId: deliveryUid,
      deliveryBoyName: "Raj Courier",
      deliveredAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Delivery boy CAN mark COD order & bill DELIVERED + COD_COLLECTED
  await assertSucceeds(
    deliveryDb.collection("orders").doc("cod_shipped").update({
      status: "DELIVERED",
      paymentStatus: "COD_COLLECTED",
      deliveryBoyId: deliveryUid,
      deliveryBoyName: "Raj Courier",
      deliveredAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    deliveryDb.collection("bills").doc("cod_shipped").update({
      orderStatus: "DELIVERED",
      paymentStatus: "COD_COLLECTED",
      updatedAt: pastDate(1000),
    })
  );
});

test("Strict 7-day window blocks late cancellation and late return requests", async () => {
  const EIGHT_DAYS_MS = 8 * 24 * 60 * 60 * 1000;
  const oldTs = pastDate(EIGHT_DAYS_MS);
  const recentTs = pastDate(2 * 24 * 60 * 60 * 1000);
  const items = [
    {
      productId: "full_detail_prod",
      title: "Handcrafted Brass Lamp",
      price: 1899.0,
      quantity: 1,
      imageKey: "home",
    },
  ];

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("orders").doc("old_placed_order").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "PLACED",
      billNumber: "INV-NB-700001",
      deliveryQrCode: "NB-700001",
      createdAt: oldTs,
      updatedAt: oldTs,
    });
    await db.collection("orders").doc("old_delivered_order").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "DELIVERED",
      billNumber: "INV-NB-700002",
      deliveryQrCode: "NB-700002",
      deliveredAt: oldTs,
      createdAt: oldTs,
      updatedAt: oldTs,
    });
    await db.collection("orders").doc("recent_delivered_order").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "DELIVERED",
      billNumber: "INV-NB-700003",
      deliveryQrCode: "NB-700003",
      deliveredAt: recentTs,
      createdAt: recentTs,
      updatedAt: recentTs,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();

  // > 7 days after order placed -> cancel MUST fail
  await assertFails(
    buyerDb.collection("orders").doc("old_placed_order").update({
      status: "CANCELLED",
      cancelReason: "Too late cancellation attempt",
      cancelledBy: "BUYER",
      cancelledAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // > 7 days after deliveredAt -> return MUST fail
  await assertFails(
    buyerDb.collection("orders").doc("old_delivered_order").update({
      status: "RETURN_REQUESTED",
      returnReason: "Too late return attempt",
      returnType: "Refund",
      returnRequestedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Within 7 days (2 days ago) -> return SUCCEEDS
  await assertSucceeds(
    buyerDb.collection("orders").doc("recent_delivered_order").update({
      status: "RETURN_REQUESTED",
      returnReason: "Within 7 days defective switch",
      returnType: "Replacement",
      returnRequestedAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );
});

test("Verified 5-star product reviews with received photos work only on buyer's delivered orders", async () => {
  const ts = pastDate(5000);
  const samplePhoto = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/";
  const items = [
    {
      productId: "prod_lamp_1",
      title: "Brass Lamp",
      price: 1899.0,
      quantity: 1,
      imageKey: "home",
    },
  ];

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("orders").doc("order_delivered_rev").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "DELIVERED",
      billNumber: "INV-NB-800001",
      deliveryQrCode: "NB-800001",
      deliveredAt: ts,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("order_placed_rev").set({
      buyerId: BUYER_UID,
      buyerName: "Alice",
      buyerPhone: "+919876543210",
      shippingAddress: "42 MG Road, Jaipur",
      sellerId: SELLER_UID,
      sellerName: "NB Craft Studio",
      items,
      totalAmount: 1899.0,
      status: "PLACED",
      billNumber: "INV-NB-800002",
      deliveryQrCode: "NB-800002",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // CANNOT review a PLACED (not yet delivered) order
  await assertFails(
    buyerDb.collection("reviews").doc("order_placed_rev_prod_lamp_1").set({
      orderId: "order_placed_rev",
      productId: "prod_lamp_1",
      productTitle: "Brass Lamp",
      sellerId: SELLER_UID,
      buyerId: BUYER_UID,
      buyerName: "Alice",
      rating: 5,
      comment: "Testing early review",
      photos: [samplePhoto],
      verifiedPurchase: true,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Unrelated user CANNOT review Alice's delivered order
  await assertFails(
    otherDb.collection("reviews").doc("order_delivered_rev_prod_lamp_1").set({
      orderId: "order_delivered_rev",
      productId: "prod_lamp_1",
      productTitle: "Brass Lamp",
      sellerId: SELLER_UID,
      buyerId: OTHER_UID,
      buyerName: "Charlie",
      rating: 1,
      comment: "Spoof review",
      photos: [],
      verifiedPurchase: true,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Buyer CAN publish 5-star review + photos on DELIVERED order
  await assertSucceeds(
    buyerDb.collection("reviews").doc("order_delivered_rev_prod_lamp_1").set({
      orderId: "order_delivered_rev",
      productId: "prod_lamp_1",
      productTitle: "Brass Lamp",
      sellerId: SELLER_UID,
      buyerId: BUYER_UID,
      buyerName: "Alice",
      rating: 5,
      comment: "Arrived safely in great packaging, brightness is awesome!",
      photos: [samplePhoto, samplePhoto],
      verifiedPurchase: true,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Unrelated user CAN read reviews, but CANNOT update Alice's review
  await assertSucceeds(otherDb.collection("reviews").get());
  await assertFails(
    otherDb.collection("reviews").doc("order_delivered_rev_prod_lamp_1").update({
      rating: 1,
      comment: "Tampered",
      updatedAt: pastDate(500),
    })
  );

  // Buyer CAN update their own review rating/photos
  await assertSucceeds(
    buyerDb.collection("reviews").doc("order_delivered_rev_prod_lamp_1").update({
      rating: 4,
      comment: "Updated after 2 days of use, still great!",
      photos: [samplePhoto],
      updatedAt: pastDate(300),
    })
  );
});

test("User countryCode and countryName tracking validates bounds and ownership", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = adminCtx().firestore();
  const ts = pastDate(5000);

  // Valid create with countryCode and countryName succeeds
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).set({
      userId: BUYER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      sellerStatus: "NONE",
      countryCode: "IN",
      countryName: "India",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid countryCode (> 3 chars) rejected
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).update({
      countryCode: "INDIA",
      updatedAt: pastDate(1000),
    })
  );

  // Owner can update to valid country code/name
  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).update({
      countryCode: "AE",
      countryName: "United Arab Emirates",
      updatedAt: pastDate(900),
    })
  );

  // Cross-user update blocked
  await assertFails(
    otherDb.collection("users").doc(BUYER_UID).update({
      countryCode: "US",
      countryName: "United States",
      updatedAt: pastDate(800),
    })
  );

  // Admin can read all user country fields
  await assertSucceeds(adminDb.collection("users").get());
});

test("Admin offer customization settings validate range/mode and block non-admins", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = adminCtx().firestore();
  const ts = pastDate(2000);

  // Non-admin cannot change offer settings
  await assertFails(
    buyerDb.collection("settings").doc("marketplace").set({
      openSellerMode: false,
      offerEnabled: true,
      globalOfferPercent: 20,
      updatedAt: ts,
    })
  );

  // Out-of-range globalOfferPercent (> 80) rejected even for Admin
  await assertFails(
    adminDb.collection("settings").doc("marketplace").set({
      openSellerMode: false,
      offerEnabled: true,
      offerTitle: "Too Big Sale",
      offerApplyMode: "ON_MRP",
      globalOfferPercent: 95,
      updatedAt: ts,
    })
  );

  // Admin can save valid offer settings with category and product overrides
  await assertSucceeds(
    adminDb.collection("settings").doc("marketplace").set({
      openSellerMode: false,
      offerEnabled: true,
      offerTitle: "Festive Mega Sale",
      offerBadgeText: "HOT OFFER",
      offerApplyMode: "EXTRA",
      globalOfferPercent: 15,
      categoryOffers: { Electronics: 25, Fashion: 30 },
      productOffers: { prod_1: 40 },
      updatedAt: ts,
    })
  );

  // Public signed-in buyer can read live offer settings
  await assertSucceeds(buyerDb.collection("settings").doc("marketplace").get());
});








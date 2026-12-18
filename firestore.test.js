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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, name = "سارة العتيبي", username = "sara_vb") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: name,
    username,
    bio: "صانعة محتوى فيديو قصير",
    avatarUrl: "",
    publicProfile: true,
    followersCount: 0,
    followingCount: 0,
    likesCount: 0,
    videosCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validVideo(ownerId, visibility = "public") {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId,
    creatorName: "سارة العتيبي",
    creatorUsername: "sara_vb",
    creatorAvatarUrl: "",
    videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
    coverUrl: "res://img_cover_alula",
    caption: "غروب العلا الساحر #السعودية #سفر",
    hashtags: ["السعودية", "سفر"],
    musicTitle: "الصوت الأصلي - سارة العتيبي",
    visibility,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("videos").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("users").where("publicProfile", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauth.collection("videos").doc("vid_1").set(validVideo(ALICE_UID)));
});

test("User profile create, update, public list, and cross-user protection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(bob.collection("users").where("publicProfile", "==", true).get());
  // Unfiltered list fails
  await assertFails(bob.collection("users").get());
  // Owner can edit bio
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      bio: "مصورة ومخرجة فيديوهات قصيرة",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob cannot edit Alice's bio
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      bio: "تم الاختراق",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob CAN increment followersCount by +1
  await assertSucceeds(
    bob.collection("users").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob CANNOT jump followersCount by +5
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      followersCount: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Ghost field rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Private settings are strictly owner-only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const payload = {
    ownerUid: ALICE_UID,
    email: "alice@example.com",
    notificationsEnabled: true,
    updatedAt: new Date(Date.now() - 1000),
  };
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("private").doc("settings").set(payload));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("settings").set(payload));
});

test("Videos create, filtered list, engagement update, and owner delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("videos").doc("vid_1").set(validVideo(ALICE_UID)));
  // Public filtered query succeeds
  await assertSucceeds(bob.collection("videos").where("visibility", "==", "public").get());
  // Owner filtered query succeeds
  await assertSucceeds(alice.collection("videos").where("ownerId", "==", ALICE_UID).get());
  // Unfiltered query fails
  await assertFails(bob.collection("videos").get());
  // Future timestamp fails
  const futureVideo = validVideo(ALICE_UID);
  futureVideo.createdAt = new Date(Date.now() + 60000);
  await assertFails(alice.collection("videos").doc("vid_future").set(futureVideo));
  // @DocumentId 'id' inside map fails
  const withId = validVideo(ALICE_UID);
  withId.id = "vid_extra";
  await assertFails(alice.collection("videos").doc("vid_extra").set(withId));
  // Bob can increment likesCount by +1
  await assertSucceeds(
    bob.collection("videos").doc("vid_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob cannot delete Alice's video
  await assertFails(bob.collection("videos").doc("vid_1").delete());
  // Owner can delete own video
  await assertSucceeds(alice.collection("videos").doc("vid_1").delete());
});

test("Likes and comments subcollections enforce ownership and visibility", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("videos").doc("vid_1").set(validVideo(ALICE_UID));
  });

  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    bob.collection("videos").doc("vid_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      videoId: "vid_1",
      createdAt: now,
    })
  );
  await assertFails(
    alice.collection("videos").doc("vid_1").collection("likes").doc(BOB_UID).delete()
  );

  await assertSucceeds(
    bob.collection("videos").doc("vid_1").collection("comments").doc("c_1").set({
      videoId: "vid_1",
      authorId: BOB_UID,
      authorName: "عمر",
      authorUsername: "omar_x",
      text: "فيديو رائع جداً!",
      visibility: "public",
      likesCount: 0,
      createdAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("videos").doc("vid_1").collection("comments").where("visibility", "==", "public").get()
  );
  await assertFails(
    alice.collection("videos").doc("vid_1").collection("comments").doc("c_1").delete()
  );
  await assertSucceeds(
    bob.collection("videos").doc("vid_1").collection("comments").doc("c_1").delete()
  );
});

test("Follows and notifications enforce sender/recipient isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const followId = `${BOB_UID}_${ALICE_UID}`;
  await assertSucceeds(
    bob.collection("follows").doc(followId).set({
      followerId: BOB_UID,
      followedId: ALICE_UID,
      createdAt: now,
    })
  );
  await assertFails(
    bob.collection("follows").doc(`${BOB_UID}_${BOB_UID}`).set({
      followerId: BOB_UID,
      followedId: BOB_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(bob.collection("follows").where("followerId", "==", BOB_UID).get());
  await assertFails(alice.collection("follows").doc(followId).delete());

  await assertSucceeds(
    bob.collection("notifications").doc("n_1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorName: "عمر",
      type: "FOLLOW",
      message: "بدأ عمر بمتابعتك",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(alice.collection("notifications").where("recipientId", "==", ALICE_UID).get());
  await assertFails(bob.collection("notifications").doc("n_1").get());
  await assertSucceeds(alice.collection("notifications").doc("n_1").update({ read: true }));
  await assertFails(alice.collection("notifications").doc("n_1").update({ message: "تم التعديل" }));
});

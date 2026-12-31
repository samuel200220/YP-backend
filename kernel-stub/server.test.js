"use strict";

const assert = require("node:assert/strict");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const { after, before, test } = require("node:test");
const { createKernelStubServer, standaloneEnvironment } = require("./server");

const tenantId = "11111111-1111-4111-8111-111111111111";
const clientHeaders = {
  "content-type": "application/json",
  "x-client-id": "test-client",
  "x-api-key": "test-api-key",
  "x-tenant-id": tenantId,
};

let server;
let stubConfig;
let baseUrl;
let painterToken;
let organizationId;
let stateDirectory;
let stateFile;

test("accepts the first duplicate Kernel credentials used by the backend env loader", () => {
  const backendDir = fs.mkdtempSync(path.join(os.tmpdir(), "kernel-stub-env-"));
  try {
    fs.writeFileSync(path.join(backendDir, ".env.local"), [
      "KSM_KERNEL_CLIENT_ID=dev-platform-backend",
      "KSM_KERNEL_API_KEY=dev-api-key",
      "KSM_KERNEL_TENANT_ID=11111111-1111-1111-1111-111111111111",
      "KSM_KERNEL_CLIENT_ID=local-yowpainter",
      "KSM_KERNEL_API_KEY=local-only-yowpainter-key",
      "KSM_KERNEL_TENANT_ID=11111111-1111-4111-8111-111111111111",
    ].join("\n"));
    fs.writeFileSync(path.join(backendDir, ".env.stub.local"), [
      "KSM_KERNEL_CLIENT_ID=local-yowpainter",
      "KSM_KERNEL_API_KEY=local-only-yowpainter-key",
      "KSM_KERNEL_TENANT_ID=11111111-1111-4111-8111-111111111111",
    ].join("\n"));

    const environment = standaloneEnvironment(backendDir);
    const acceptedClients = JSON.parse(environment.KERNEL_STUB_ACCEPTED_CLIENTS);
    assert.ok(acceptedClients.some((credential) =>
      credential.clientId === "dev-platform-backend"
      && credential.apiKey === "dev-api-key"
      && credential.tenantId === "11111111-1111-1111-1111-111111111111"));
    assert.ok(acceptedClients.some((credential) =>
      credential.clientId === "local-yowpainter"
      && credential.apiKey === "local-only-yowpainter-key"
      && credential.tenantId === "11111111-1111-4111-8111-111111111111"));
  } finally {
    fs.rmSync(backendDir, { recursive: true, force: true });
  }
});

async function request(path, { method = "GET", headers = {}, body } = {}) {
  const mergedHeaders = { ...clientHeaders, ...headers };
  if (body instanceof FormData) delete mergedHeaders["content-type"];
  return fetch(`${baseUrl}${path}`, {
    method,
    headers: mergedHeaders,
    body,
  });
}

async function responseData(response) {
  const json = await response.json();
  assert.equal(json.success, true, json.message);
  return json.data;
}

before(async () => {
  stateDirectory = fs.mkdtempSync(path.join(os.tmpdir(), "kernel-stub-ratings-"));
  stateFile = path.join(stateDirectory, "state.json");
  const instance = createKernelStubServer({
    KERNEL_STUB_PORT: "0",
    KERNEL_CLIENT_ID: "test-client",
    KERNEL_API_KEY: "test-api-key",
    KERNEL_TENANT_ID: tenantId,
    KERNEL_BOOTSTRAP_CLIENT_ID: "test-client",
    KERNEL_BOOTSTRAP_API_KEY: "test-api-key",
    KERNEL_STUB_ADMIN_TOKEN: "test-admin-token",
    KERNEL_STUB_STATE_FILE: stateFile,
    KERNEL_STUB_ACCEPTED_CLIENTS: JSON.stringify([{
      clientId: "dev-platform-backend",
      apiKey: "dev-api-key",
      tenantId: "11111111-1111-1111-1111-111111111111",
    }]),
  });
  server = instance.server;
  stubConfig = instance.config;
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  baseUrl = `http://127.0.0.1:${server.address().port}`;
  stubConfig.publicBaseUrl = baseUrl;
});

after(async () => {
  if (server) await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
  if (stateDirectory) fs.rmSync(stateDirectory, { recursive: true, force: true });
});

test("seeds idempotently and supports the Kernel auth, commerce, billing and utility contracts", async () => {
  const health = await fetch(`${baseUrl}/health`);
  assert.equal(health.status, 200);
  assert.equal((await health.json()).service, "kernel-stub");

  const jwks = await fetch(`${baseUrl}/.well-known/jwks.json`);
  const keys = await jwks.json();
  assert.equal(keys.keys.length, 1);
  assert.equal(keys.keys[0].alg, "RS256");

  const blockedSeed = await fetch(`${baseUrl}/__admin/seed`, { method: "POST", body: "{}" });
  assert.equal(blockedSeed.status, 401);

  const seeded = await fetch(`${baseUrl}/__admin/seed`, {
    method: "POST",
    headers: { authorization: "Bearer test-admin-token", "content-type": "application/json" },
    body: "{}",
  });
  const seedData = await responseData(seeded);
  organizationId = seedData.painter.organizationId;
  const seededAgain = await fetch(`${baseUrl}/__admin/seed`, {
    method: "POST",
    headers: { authorization: "Bearer test-admin-token", "content-type": "application/json" },
    body: "{}",
  });
  assert.equal((await responseData(seededAgain)).painter.userId, seedData.painter.userId);

  const missingClient = await fetch(`${baseUrl}/api/auth/login`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ principal: "claire-lescure@yowpainter.test", password: "PainterLocal123!" }),
  });
  assert.equal(missingClient.status, 401);

  const invalidLogin = await request("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ principal: "claire-lescure@yowpainter.test", password: "incorrect" }),
  });
  assert.equal(invalidLogin.status, 401);

  const login = await request("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ principal: "claire-lescure@yowpainter.test", password: "PainterLocal123!" }),
  });
  const session = await responseData(login);
  painterToken = session.accessToken;
  assert.equal(session.emailVerified, true);
  assert.equal(session.organizations[0].organizationId, organizationId);

  const profile = await request("/api/users/me", {
    headers: { authorization: `Bearer ${painterToken}` },
  });
  assert.equal((await responseData(profile)).email, "claire-lescure@yowpainter.test");

  const contexts = await request("/api/auth/discover-sign-up-contexts", {
    method: "POST",
    body: JSON.stringify({ organizationCode: "yow-painter" }),
  });
  const discovery = await responseData(contexts);
  assert.equal(discovery.contexts[0].organizationCode, "yow-painter");
  const legacyEnvironmentContexts = await request("/api/auth/discover-sign-up-contexts", {
    method: "POST",
    headers: {
      "x-client-id": "dev-platform-backend",
      "x-api-key": "dev-api-key",
      "x-tenant-id": "11111111-1111-1111-1111-111111111111",
    },
    body: JSON.stringify({ organizationCode: "yow-painter" }),
  });
  assert.equal(legacyEnvironmentContexts.status, 200);

  const signup = await request("/api/auth/sign-up", {
    method: "POST",
    body: JSON.stringify({
      firstName: "Test",
      lastName: "Artist",
      username: "test-artist@yowpainter.test",
      email: "test-artist@yowpainter.test",
      password: "TestPassword123!",
      accountType: "BUSINESS",
      businessType: "ART",
      onboardingData: { slug: "test-artist", artistName: "Test Artist", organizationCode: "test-artist" },
    }),
  });
  const newSession = await responseData(signup);
  assert.equal(newSession.actorType, "BUSINESS");
  assert.equal(newSession.organizations[0].organizationCode, "test-artist");

  const adminLogin = await request("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ principal: "admin@yowpainter.test", password: "AdminLocal123!" }),
  });
  const adminSession = await responseData(adminLogin);
  const adminHeaders = { authorization: `Bearer ${adminSession.accessToken}` };

  const anonymousGovernance = await request("/api/administration/governance/business-actors");
  assert.equal(anonymousGovernance.status, 401);
  const painterGovernance = await request("/api/administration/governance/business-actors", {
    headers: { authorization: `Bearer ${newSession.accessToken}` },
  });
  assert.equal(painterGovernance.status, 403);

  const actor = await request("/api/actors/onboarding", {
    method: "POST",
    headers: { authorization: `Bearer ${newSession.accessToken}` },
    body: JSON.stringify({ code: "test-artist", name: "Test Artist", businessId: "test-artist" }),
  });
  assert.ok((await responseData(actor)).actorId);

  const organizationIdForSignup = newSession.organizations[0].organizationId;
  const pendingActors = await request("/api/administration/governance/business-actors?status=PENDING_REVIEW", {
    headers: adminHeaders,
  });
  const pendingActorData = await responseData(pendingActors);
  assert.ok(pendingActorData.some((item) => item.id === newSession.actorId));
  const approvedActor = await request(`/api/administration/governance/business-actors/${newSession.actorId}`, {
    method: "POST",
    headers: adminHeaders,
    body: JSON.stringify({ action: "APPROVE", reason: "local test" }),
  });
  assert.equal((await responseData(approvedActor)).governanceStatus, "APPROVED");

  const pendingOrganizations = await request("/api/administration/governance/organizations?status=PENDING_REVIEW", {
    headers: adminHeaders,
  });
  assert.ok((await responseData(pendingOrganizations))
    .some((item) => item.id === organizationIdForSignup));
  const governedOrganization = await request(
    `/api/administration/governance/organizations/${organizationIdForSignup}`,
    {
      method: "POST",
      headers: adminHeaders,
      body: JSON.stringify({ action: "APPROVE", reason: "local test" }),
    },
  );
  assert.equal((await responseData(governedOrganization)).status, "APPROVED");

  const approvedOrganization = await request(`/api/organizations/${organizationIdForSignup}/approve`, {
    method: "POST",
    headers: adminHeaders,
    body: JSON.stringify({ reason: "test" }),
  });
  assert.equal((await responseData(approvedOrganization)).approved, true);
  const plan = await request(`/api/organizations/${organizationIdForSignup}/commercial-subscriptions`, {
    method: "POST",
    headers: adminHeaders,
    body: JSON.stringify({ planCode: "COMMERCE" }),
  });
  assert.equal((await responseData(plan)).planCode, "COMMERCE");
  const rolesList = await request("/api/administration/roles", { headers: adminHeaders });
  const organizationRole = (await responseData(rolesList)).find((role) => role.code === "ORGANIZATION_ADMIN");
  const assignedRole = await request(`/api/administration/users/${newSession.userId}/roles`, {
    method: "POST",
    headers: adminHeaders,
    body: JSON.stringify({ roleId: organizationRole.id, scopeType: "ORGANIZATION", scopeId: organizationIdForSignup }),
  });
  assert.equal((await responseData(assignedRole)).userId, newSession.userId);

  const roles = await request("/api/administration/roles/defaults", {
    method: "POST",
    headers: { authorization: `Bearer ${newSession.accessToken}` },
    body: "{}",
  });
  assert.ok((await responseData(roles)).some((role) => role.code === "ORGANIZATION_ADMIN"));

  const newOrganization = await request("/api/organizations", {
    method: "POST",
    headers: adminHeaders,
    body: JSON.stringify({
      businessActorId: newSession.actorId,
      code: "second-test-artist",
      email: "second@yowpainter.test",
      shortName: "Second",
      longName: "Second Artist",
    }),
  });
  const createdOrganization = await responseData(newOrganization);
  const organizationSearch = await request("/api/organizations/search?q=second-test-artist", {
    headers: adminHeaders,
  });
  assert.equal((await responseData(organizationSearch))[0].id, createdOrganization.id);

  const product = await request("/api/products", {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}`, "x-organization-id": organizationId },
    body: JSON.stringify({
      organizationId,
      sku: "TEST-ART-1",
      name: "Test artwork",
      unitPrice: 125,
      currency: "XAF",
      status: "ACTIVE",
    }),
  });
  const createdProduct = await responseData(product);
  const duplicateProduct = await request("/api/products", {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}`, "x-organization-id": organizationId },
    body: JSON.stringify({
      organizationId,
      sku: "TEST-ART-1",
      name: "Test artwork",
      unitPrice: 125,
      currency: "XAF",
      status: "ACTIVE",
    }),
  });
  assert.equal((await responseData(duplicateProduct)).id, createdProduct.id);
  const products = await request(`/api/products?organizationId=${organizationId}`, {
    headers: { authorization: `Bearer ${painterToken}` },
  });
  assert.ok((await responseData(products)).some((item) => item.id === createdProduct.id));

  const order = await request("/api/sales/orders", {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}`, "x-organization-id": organizationId },
    body: JSON.stringify({ organizationId, productId: createdProduct.id, quantity: 2, unitPrice: 125, currency: "XAF" }),
  });
  const createdOrder = await responseData(order);
  const confirmed = await request(`/api/sales/orders/${createdOrder.id}/confirm`, {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}` },
    body: "{}",
  });
  assert.equal((await responseData(confirmed)).status, "CONFIRMED");

  const payment = await request("/api/payments/orders", {
    method: "POST",
    body: JSON.stringify({
      clientId: "local-yowpainter",
      serviceCode: "YOWPAINTER",
      idempotencyKey: "test-payment-1",
      amount: 125,
      currency: "XAF",
    }),
  });
  const paymentOrder = await responseData(payment);
  assert.equal(paymentOrder.status, "PENDING");
  const refreshedPayment = await request(`/api/payments/orders/${paymentOrder.id}/refresh`, { method: "POST" });
  assert.equal((await responseData(refreshedPayment)).status, "SUCCESS");

  const legacyPayment = await request("/api/paiement", {
    method: "POST",
    body: JSON.stringify({
      reference: "legacy-1",
      amount: 25,
      currency: "XAF",
      counterpartyThirdPartyId: "third-party-1",
    }),
  });
  const legacyPaymentData = await legacyPayment.json();
  assert.equal(legacyPaymentData.reference, "legacy-1");
  const legacyByCustomer = await request("/api/paiement/client/third-party-1");
  assert.equal((await legacyByCustomer.json())[0].id, legacyPaymentData.id);

  const form = new FormData();
  form.set("file", new Blob(["stub file"], { type: "text/plain" }), "stub.txt");
  const uploaded = await request("/api/files?documentType=ARTWORK_IMAGE&public=true", {
    method: "POST",
    headers: {
      "x-client-id": "test-client",
      "x-api-key": "test-api-key",
      "x-tenant-id": tenantId,
      "x-organization-id": organizationId,
      authorization: `Bearer ${painterToken}`,
    },
    body: form,
  });
  const file = await responseData(uploaded);
  assert.equal(file.fileName, "stub.txt");
  const signedUrl = await request(`/api/files/${file.id}/signed-url`, {
    headers: { authorization: `Bearer ${painterToken}` },
  });
  const publicFileUrl = (await responseData(signedUrl)).url;
  assert.equal((await fetch(publicFileUrl)).status, 200);

  const wallet = await request("/api/v1/blockchain/wallets", {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}`, "x-organization-id": organizationId },
    body: JSON.stringify({ organizationId, label: "test-wallet" }),
  });
  const createdWallet = await responseData(wallet);
  const signature = await request("/api/v1/blockchain/crypto/sign", {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}` },
    body: JSON.stringify({ privateKey: createdWallet.privateKey, payload: "verify me" }),
  });
  assert.ok((await responseData(signature)).signature);
  const transaction = await request("/api/v1/blockchain/transactions", {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}`, "x-organization-id": organizationId },
    body: JSON.stringify({ organizationId, chainCode: "LOCAL", transactionType: "ARTWORK_CREATED" }),
  });
  assert.equal((await responseData(transaction)).status, "MINED");
  const chainValidation = await request(`/api/v1/blockchain/validate?organizationId=${organizationId}&chainCode=LOCAL`, {
    headers: { authorization: `Bearer ${painterToken}` },
  });
  assert.equal((await responseData(chainValidation)).valid, true);

  const notification = await request("/api/notifications/deliveries", {
    method: "POST",
    headers: { authorization: `Bearer ${painterToken}` },
    body: JSON.stringify({ recipientAddress: "test@yowpainter.test", subject: "Test", body: "Local notification" }),
  });
  assert.equal((await responseData(notification)).status, "SENT");
  const deliveries = await request("/api/notifications/deliveries", {
    headers: { authorization: `Bearer ${painterToken}` },
  });
  assert.equal((await deliveries.json()).length, 1);

  const applicationId = "7e5c9a10-0000-4000-8000-000000000001";
  const like = await request(
    `/api/v1/ratings/like-or-dislike?userId=${newSession.userId}&entityId=${applicationId}&entityType=APPLICATION&isLike=true`,
    { method: "POST", headers: { authorization: `Bearer ${newSession.accessToken}` } },
  );
  assert.equal(like.status, 200);
  const hasLiked = await request(
    `/api/v1/ratings/hasLiked?userId=${newSession.userId}&entityId=${applicationId}`,
    { headers: { authorization: `Bearer ${newSession.accessToken}` } },
  );
  assert.equal(await hasLiked.json(), true);
  const likes = await request(`/api/v1/ratings/totalLikes?entityId=${applicationId}`);
  assert.equal(await likes.json(), 1);

  const rating = await request(
    `/api/v1/ratings/rate-application?userId=${newSession.userId}&entityId=${applicationId}&entityType=APPLICATION&score=5&feedback=Great`,
    { method: "POST", headers: { authorization: `Bearer ${newSession.accessToken}` } },
  );
  assert.equal(rating.status, 200);
  const updatedRating = await request(
    `/api/v1/ratings/rate-application?userId=${newSession.userId}&entityId=${applicationId}&entityType=APPLICATION&score=3&feedback=Updated`,
    { method: "POST", headers: { authorization: `Bearer ${newSession.accessToken}` } },
  );
  assert.equal(updatedRating.status, 200);
  const storedScores = JSON.parse(fs.readFileSync(stateFile, "utf8")).ratings
    .filter((item) => item.kind === "score");
  assert.equal(storedScores.length, 1);
  assert.equal(storedScores[0].score, 3);
  assert.equal(storedScores[0].feedback, "Updated");
  const comment = await request("/api/v1/ratings/comments", {
    method: "POST",
    headers: { authorization: `Bearer ${newSession.accessToken}` },
    body: JSON.stringify({
      content: "Local test testimonial",
      commentByUser: newSession.userId,
      commentByName: "Test Artist",
      entityId: applicationId,
      entityType: "APPLICATION",
    }),
  });
  const createdComment = await comment.json();
  assert.equal(comment.status, 201);
  assert.equal(createdComment.content, "Local test testimonial");
  const comments = await request(`/api/v1/ratings/comments/by-entityId?entityId=${applicationId}`);
  assert.equal((await comments.json()).length, 1);
  const reply = await request(`/api/v1/ratings/comment_replies/${createdComment.id}`, {
    method: "POST",
    headers: { authorization: `Bearer ${newSession.accessToken}` },
    body: JSON.stringify({
      content: "Local test reply",
      replyByUserId: newSession.userId,
      replyByName: "Test Artist",
    }),
  });
  assert.equal(reply.status, 201);
  const replies = await request(`/api/v1/ratings/comment_replies/${createdComment.id}`);
  assert.equal((await replies.json())[0].content, "Local test reply");
});

test("persists seeded Kernel identities across stub restarts", async () => {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), "kernel-stub-test-"));
  const stateFile = path.join(directory, "state.json");
  let instance;
  let localServer;
  let localBaseUrl;

  async function start() {
    instance = createKernelStubServer({
      KERNEL_STUB_PORT: "0",
      KERNEL_CLIENT_ID: "test-client",
      KERNEL_API_KEY: "test-api-key",
      KERNEL_TENANT_ID: tenantId,
      KERNEL_STUB_ADMIN_TOKEN: "test-admin-token",
      KERNEL_STUB_STATE_FILE: stateFile,
    });
    localServer = instance.server;
    await new Promise((resolve) => localServer.listen(0, "127.0.0.1", resolve));
    localBaseUrl = `http://127.0.0.1:${localServer.address().port}`;
  }

  async function stop() {
    if (localServer) {
      await new Promise((resolve, reject) => localServer.close((error) => error ? reject(error) : resolve()));
      localServer = null;
    }
  }

  async function loginPainter() {
    const response = await fetch(`${localBaseUrl}/api/auth/login`, {
      method: "POST",
      headers: clientHeaders,
      body: JSON.stringify({ principal: "claire-lescure@yowpainter.test", password: "PainterLocal123!" }),
    });
    return responseData(response);
  }

  try {
    await start();
    const seeded = await fetch(`${localBaseUrl}/__admin/seed`, {
      method: "POST",
      headers: { authorization: "Bearer test-admin-token", "content-type": "application/json" },
      body: "{}",
    });
    const originalUserId = (await responseData(seeded)).painter.userId;
    await stop();

    await start();
    const session = await loginPainter();
    assert.equal(session.userId, originalUserId);
  } finally {
    await stop();
    fs.rmSync(directory, { recursive: true, force: true });
  }
});

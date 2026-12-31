"use strict";

const crypto = require("node:crypto");
const fs = require("node:fs");
const http = require("node:http");
const path = require("node:path");

const DEFAULT_TENANT_ID = "11111111-1111-4111-8111-111111111111";
const DEFAULT_PLATFORM_ORG_ID = "22222222-2222-4222-8222-222222222222";
const DEFAULT_PLATFORM_ORG_CODE = "yow-painter";
const MAX_BODY_BYTES = 16 * 1024 * 1024;
const DEFAULT_ADMIN_TOKEN = "local-only-kernel-stub-admin";

function readEnvFile(file) {
  if (!fs.existsSync(file)) return {};
  const values = {};
  for (const line of fs.readFileSync(file, "utf8").split(/\r?\n/)) {
    const match = /^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$/.exec(line);
    if (!match) continue;
    let value = match[2];
    if ((value.startsWith('"') && value.endsWith('"'))
      || (value.startsWith("'") && value.endsWith("'"))) {
      value = value.slice(1, -1);
    }
    if (!(match[1] in values)) values[match[1]] = value;
  }
  return values;
}

function clientCredential(source, bootstrap = false) {
  const clientId = (bootstrap && (source.KSM_KERNEL_BOOTSTRAP_CLIENT_ID || source.KERNEL_BOOTSTRAP_CLIENT_ID))
    || source.KSM_KERNEL_CLIENT_ID
    || source.KERNEL_CLIENT_ID;
  const apiKey = (bootstrap && (source.KSM_KERNEL_BOOTSTRAP_API_KEY || source.KERNEL_BOOTSTRAP_API_KEY))
    || source.KSM_KERNEL_API_KEY
    || source.KERNEL_API_KEY;
  const tenantId = source.KSM_KERNEL_TENANT_ID || source.KERNEL_TENANT_ID;
  return clientId && apiKey && tenantId ? { clientId, apiKey, tenantId } : null;
}

function uniqueCredentials(credentials) {
  const unique = new Map();
  for (const credential of credentials) {
    if (credential) unique.set(JSON.stringify(credential), credential);
  }
  return [...unique.values()];
}

function standaloneEnvironment(backendDir = path.resolve(__dirname, "..")) {
  const local = readEnvFile(path.join(backendDir, ".env.local"));
  const stub = readEnvFile(path.join(backendDir, ".env.stub.local"));
  const processEnvironment = { ...process.env };
  const environment = { ...local, ...processEnvironment, ...stub };
  const normalCredentials = uniqueCredentials([
    clientCredential(local),
    clientCredential(processEnvironment),
    clientCredential(stub),
  ]);
  const bootstrapCredentials = uniqueCredentials([
    clientCredential(local, true),
    clientCredential(processEnvironment, true),
    clientCredential(stub, true),
  ]);

  environment.KERNEL_CLIENT_ID = environment.KSM_KERNEL_CLIENT_ID || environment.KERNEL_CLIENT_ID;
  environment.KERNEL_API_KEY = environment.KSM_KERNEL_API_KEY || environment.KERNEL_API_KEY;
  environment.KERNEL_TENANT_ID = environment.KSM_KERNEL_TENANT_ID || environment.KERNEL_TENANT_ID;
  environment.KERNEL_BOOTSTRAP_CLIENT_ID =
    environment.KSM_KERNEL_BOOTSTRAP_CLIENT_ID || environment.KERNEL_BOOTSTRAP_CLIENT_ID;
  environment.KERNEL_BOOTSTRAP_API_KEY =
    environment.KSM_KERNEL_BOOTSTRAP_API_KEY || environment.KERNEL_BOOTSTRAP_API_KEY;
  environment.KERNEL_BOOTSTRAP_ADMIN_USERNAME =
    environment.KSM_KERNEL_BOOTSTRAP_ADMIN_USERNAME || environment.KERNEL_BOOTSTRAP_ADMIN_USERNAME;
  environment.KERNEL_BOOTSTRAP_ADMIN_PASSWORD =
    environment.KSM_KERNEL_BOOTSTRAP_ADMIN_PASSWORD || environment.KERNEL_BOOTSTRAP_ADMIN_PASSWORD;
  environment.KERNEL_SYSTEM_USER_EMAIL =
    environment.KSM_KERNEL_SYSTEM_USER_EMAIL || environment.KERNEL_SYSTEM_USER_EMAIL;
  environment.KERNEL_SYSTEM_USER_PASSWORD =
    environment.KSM_KERNEL_SYSTEM_USER_PASSWORD || environment.KERNEL_SYSTEM_USER_PASSWORD;
  environment.KERNEL_SIGNUP_PLATFORM_ORG_CODE =
    environment.KSM_KERNEL_SIGNUP_PLATFORM_ORG_CODE || environment.KERNEL_SIGNUP_PLATFORM_ORG_CODE;
  environment.KERNEL_DEFAULT_PLAN_CODE =
    environment.KSM_KERNEL_DEFAULT_PLAN_CODE || environment.KERNEL_DEFAULT_PLAN_CODE;
  environment.KERNEL_STUB_PORT = environment.KERNEL_STUB_PORT || "8080";
  environment.KERNEL_STUB_PUBLIC_BASE_URL =
    environment.KERNEL_STUB_PUBLIC_BASE_URL || environment.KSM_KERNEL_BASE_URL;
  environment.KERNEL_STUB_STATE_FILE =
    environment.KERNEL_STUB_STATE_FILE || path.join(__dirname, "data", "state.json");
  environment.KERNEL_STUB_ACCEPTED_CLIENTS = JSON.stringify(normalCredentials);
  environment.KERNEL_STUB_ACCEPTED_BOOTSTRAP_CLIENTS = JSON.stringify(bootstrapCredentials);
  return environment;
}

const emptyState = () => ({
  users: [],
  organizations: [],
  actors: [],
  roles: [],
  ratings: [],
  comments: [],
  commentReplies: [],
  products: [],
  salesOrders: [],
  paymentOrders: [],
  payments: [],
  wallets: [],
  transactions: [],
  files: [],
  notifications: [],
  refreshTokens: {},
  verificationTokens: {},
  resetTokens: {},
  mfaChallenges: {},
});

function readState(file) {
  if (!file || !fs.existsSync(file)) return emptyState();
  const parsed = JSON.parse(fs.readFileSync(file, "utf8"));
  return { ...emptyState(), ...parsed };
}

function constantTimeEqual(left, right) {
  const a = Buffer.from(String(left || ""));
  const b = Buffer.from(String(right || ""));
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

function hashPassword(password, salt = crypto.randomBytes(16).toString("hex")) {
  const hash = crypto.scryptSync(password, salt, 64).toString("hex");
  return `${salt}:${hash}`;
}

function passwordMatches(password, storedHash) {
  if (typeof storedHash !== "string" || !storedHash.includes(":")) return false;
  const [salt, expectedHex] = storedHash.split(":");
  const actual = crypto.scryptSync(password, salt, 64);
  const expected = Buffer.from(expectedHex, "hex");
  return actual.length === expected.length && crypto.timingSafeEqual(actual, expected);
}

function base64url(value) {
  return Buffer.from(value).toString("base64url");
}

function slugify(value) {
  return String(value || "artist")
    .normalize("NFKD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9\s-]/g, "")
    .replace(/\s+/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-|-$/g, "") || "artist";
}

function jsonResponse(res, status, value) {
  if (res.writableEnded) return;
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
  });
  res.end(JSON.stringify(value));
}

function apiResponse(res, data, status = 200, message = "Success") {
  jsonResponse(res, status, {
    success: true,
    data,
    message,
    errorCode: null,
    timestamp: new Date().toISOString(),
  });
}

function apiError(res, status, message, errorCode = "STUB_ERROR") {
  jsonResponse(res, status, {
    success: false,
    data: null,
    message,
    errorCode,
    timestamp: new Date().toISOString(),
  });
}

function rawJson(res, status, value) {
  jsonResponse(res, status, value);
}

function readBody(req, maxBytes = MAX_BODY_BYTES) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let size = 0;
    req.on("data", (chunk) => {
      size += chunk.length;
      if (size > maxBytes) {
        reject(Object.assign(new Error("Request body is too large"), { statusCode: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", reject);
  });
}

function parseJson(buffer) {
  if (!buffer.length) return {};
  try {
    return JSON.parse(buffer.toString("utf8"));
  } catch {
    throw Object.assign(new Error("Request body must be valid JSON"), { statusCode: 400 });
  }
}

function parseMultipart(buffer, contentType) {
  const boundaryMatch = /boundary=(?:"([^"]+)"|([^;]+))/i.exec(contentType || "");
  if (!boundaryMatch) throw Object.assign(new Error("Multipart boundary is missing"), { statusCode: 400 });
  const boundary = Buffer.from(`--${boundaryMatch[1] || boundaryMatch[2]}`);
  const start = buffer.indexOf(boundary);
  const headerStart = buffer.indexOf(Buffer.from("\r\n\r\n"), start);
  const end = buffer.indexOf(boundary, headerStart + 4);
  if (start < 0 || headerStart < 0 || end < 0) {
    throw Object.assign(new Error("Multipart file part is invalid"), { statusCode: 400 });
  }
  const headers = buffer.subarray(start + boundary.length, headerStart).toString("utf8");
  const disposition = /content-disposition:[^\r\n]*filename="([^"]*)"/i.exec(headers);
  const contentTypeMatch = /content-type:\s*([^\r\n]+)/i.exec(headers);
  const content = buffer.subarray(headerStart + 4, end - 2);
  return {
    fileName: disposition?.[1] || "upload.bin",
    contentType: contentTypeMatch?.[1]?.trim() || "application/octet-stream",
    content,
  };
}

function readCredentialList(value) {
  if (!value) return [];
  try {
    const parsed = JSON.parse(value);
    return Array.isArray(parsed)
      ? parsed.filter((item) => item?.clientId && item?.apiKey && item?.tenantId)
      : [];
  } catch {
    throw new Error("Kernel stub credential configuration is invalid JSON");
  }
}

function createKernelStubServer(environment = process.env) {
  const config = {
    port: Number(environment.KERNEL_STUB_PORT || 8080),
    host: environment.KERNEL_STUB_HOST || "127.0.0.1",
    clientId: environment.KERNEL_CLIENT_ID || "local-yowpainter",
    apiKey: environment.KERNEL_API_KEY || "local-only-yowpainter-key",
    tenantId: environment.KERNEL_TENANT_ID || DEFAULT_TENANT_ID,
    bootstrapClientId: environment.KERNEL_BOOTSTRAP_CLIENT_ID || environment.KERNEL_CLIENT_ID || "local-yowpainter",
    bootstrapApiKey: environment.KERNEL_BOOTSTRAP_API_KEY || environment.KERNEL_API_KEY || "local-only-yowpainter-key",
    bootstrapAdminUsername: environment.KERNEL_BOOTSTRAP_ADMIN_USERNAME || "admin@yowpainter.test",
    bootstrapAdminPassword: environment.KERNEL_BOOTSTRAP_ADMIN_PASSWORD || "AdminLocal123!",
    systemUserEmail: environment.KERNEL_SYSTEM_USER_EMAIL || "system@yowpainter.test",
    systemUserPassword: environment.KERNEL_SYSTEM_USER_PASSWORD || "SystemLocal123!",
    testPainterEmail: environment.KERNEL_STUB_TEST_EMAIL || "claire-lescure@yowpainter.test",
    testPainterPassword: environment.KERNEL_STUB_TEST_PASSWORD || "PainterLocal123!",
    signupPlatformOrgCode: environment.KERNEL_SIGNUP_PLATFORM_ORG_CODE || DEFAULT_PLATFORM_ORG_CODE,
    defaultPlanCode: environment.KERNEL_DEFAULT_PLAN_CODE || "COMMERCE",
    autoVerifyEmail: environment.KERNEL_STUB_AUTO_VERIFY_EMAIL !== "false",
    publicBaseUrl: environment.KERNEL_STUB_PUBLIC_BASE_URL
      || `http://localhost:${environment.KERNEL_STUB_PORT || 8080}`,
    adminToken: environment.KERNEL_STUB_ADMIN_TOKEN || DEFAULT_ADMIN_TOKEN,
    stateFile: environment.KERNEL_STUB_STATE_FILE === ""
      ? null
      : environment.KERNEL_STUB_STATE_FILE || path.join(__dirname, "data", "state.json"),
    acceptedClientCredentials: readCredentialList(environment.KERNEL_STUB_ACCEPTED_CLIENTS),
    acceptedBootstrapCredentials: readCredentialList(environment.KERNEL_STUB_ACCEPTED_BOOTSTRAP_CLIENTS),
  };
  config.acceptedClientCredentials.unshift({
    clientId: config.clientId,
    apiKey: config.apiKey,
    tenantId: config.tenantId,
  });
  config.acceptedBootstrapCredentials.unshift({
    clientId: config.bootstrapClientId,
    apiKey: config.bootstrapApiKey,
    tenantId: config.tenantId,
  });

  const state = readState(config.stateFile);
  const { privateKey, publicKey } = crypto.generateKeyPairSync("rsa", {
    modulusLength: 2048,
    publicKeyEncoding: { type: "spki", format: "pem" },
    privateKeyEncoding: { type: "pkcs8", format: "pem" },
  });
  const keyId = crypto.randomUUID();
  const publicJwk = {
    ...crypto.createPublicKey(publicKey).export({ format: "jwk" }),
    kid: keyId,
    alg: "RS256",
    use: "sig",
  };

  function persistState() {
    if (!config.stateFile) return;
    fs.mkdirSync(path.dirname(config.stateFile), { recursive: true });
    const temporaryFile = `${config.stateFile}.tmp`;
    fs.writeFileSync(temporaryFile, JSON.stringify(state, null, 2), { mode: 0o600 });
    fs.renameSync(temporaryFile, config.stateFile);
  }

  function findUserByEmail(email) {
    const normalizedEmail = String(email || "").trim().toLowerCase();
    return state.users.find((user) => user.email.toLowerCase() === normalizedEmail);
  }

  function ensureOrganization({ id, code, name, businessActorId = null, email = null }) {
    const normalizedCode = String(code || DEFAULT_PLATFORM_ORG_CODE);
    let organization = state.organizations.find(
      (item) => item.code.toLowerCase() === normalizedCode.toLowerCase(),
    );
    if (!organization) {
      organization = {
        id: id || crypto.randomUUID(),
        tenantId: config.tenantId,
        businessActorId,
        code: normalizedCode,
        shortName: name || normalizedCode,
        longName: name || normalizedCode,
        email,
        approved: true,
        status: "APPROVED",
        planCode: config.defaultPlanCode,
        services: ["COMMERCE", "PRODUCT", "SALES", "NOTIFICATION"],
      };
      state.organizations.push(organization);
    } else {
      organization.businessActorId ||= businessActorId;
      organization.email ||= email;
      organization.shortName ||= name || normalizedCode;
      organization.longName ||= name || normalizedCode;
      organization.status ||= organization.approved ? "APPROVED" : "PENDING_REVIEW";
    }
    return organization;
  }

  function upsertUser({
    email,
    password,
    firstName,
    lastName,
    accountType = "BUSINESS",
    actorId = crypto.randomUUID(),
    organizationCode,
    organizationName,
    permissions = [],
    roles,
  }) {
    const normalizedEmail = String(email || "").trim().toLowerCase();
    if (!normalizedEmail || !String(password || "")) {
      throw Object.assign(new Error("Seed user email and password are required"), { statusCode: 400 });
    }
    const existing = findUserByEmail(normalizedEmail);
    const business = accountType.toUpperCase() === "BUSINESS";
    const businessActorId = business ? (existing?.actorId || actorId) : null;
    const organization = ensureOrganization({
      code: organizationCode || (business ? slugify(organizationName || normalizedEmail.split("@")[0]) : config.signupPlatformOrgCode),
      name: organizationName || `${firstName || ""} ${lastName || ""}`.trim() || normalizedEmail,
      businessActorId,
      email: normalizedEmail,
    });
    const user = {
      id: existing?.id || crypto.randomUUID(),
      tenantId: config.tenantId,
      actorId: businessActorId,
      username: normalizedEmail,
      email: normalizedEmail,
      firstName: firstName || normalizedEmail.split("@")[0],
      lastName: lastName || "",
      phoneNumber: null,
      accountStatus: "ACTIVE",
      commercialPlanCode: organization.planCode || config.defaultPlanCode,
      onboardingStatus: "COMPLETED",
      onboardingStep: 4,
      actorType: accountType.toUpperCase(),
      profilePictureUrl: null,
      locale: "fr",
      emailVerified: true,
      emailVerifiedAt: new Date().toISOString(),
      mfaEnabled: existing?.mfaEnabled || false,
      mfaChannel: existing?.mfaChannel || null,
      passwordChangeRequired: false,
      registrationStatus: "ACTIVE",
      passwordHash: hashPassword(String(password)),
      organizationIds: [organization.id],
      roles: roles || (business ? ["ROLE_ARTIST"] : ["ROLE_BUYER"]),
      permissions: [...new Set(permissions)],
    };
    if (existing) Object.assign(existing, user);
    else state.users.push(user);
    if (business) {
      const actor = state.actors.find((item) => item.id === businessActorId);
      if (!actor) {
        state.actors.push({
          id: businessActorId,
          actorId: businessActorId,
          code: organization.code,
          name: organization.longName,
          businessId: organization.code,
          type: "ART",
          role: "OWNER",
          governanceStatus: organization.approved ? "APPROVED" : "PENDING_REVIEW",
        });
      } else {
        actor.governanceStatus ||= organization.approved ? "APPROVED" : "PENDING_REVIEW";
      }
    }
    return user;
  }

  function seedDefaults() {
    const platform = ensureOrganization({
      id: DEFAULT_PLATFORM_ORG_ID,
      code: config.signupPlatformOrgCode,
      name: "YowPainter",
    });
    if (!state.roles.some((role) => role.code === "ORGANIZATION_ADMIN")) {
      state.roles.push({
        id: crypto.randomUUID(),
        tenantId: config.tenantId,
        code: "ORGANIZATION_ADMIN",
        name: "Organization administrator",
        scopeType: "ORGANIZATION",
        permissions: ["organizations:write", "ROLE_ORGANIZATION_ADMIN"],
      });
    }
    if (!state.roles.some((role) => role.code === "TENANT_ADMIN")) {
      state.roles.push({
        id: crypto.randomUUID(),
        tenantId: config.tenantId,
        code: "TENANT_ADMIN",
        name: "Tenant administrator",
        scopeType: "TENANT",
        permissions: ["organizations:write", "ROLE_TENANT_ADMIN"],
      });
    }
    const painter = upsertUser({
      email: config.testPainterEmail,
      password: config.testPainterPassword,
      firstName: "Claire",
      lastName: "Lescure",
      accountType: "BUSINESS",
      organizationCode: "claire-lescure",
      organizationName: "Claire Lescure",
      permissions: ["ROLE_ARTIST", "artworks:read", "artworks:write", "products:read", "products:write"],
    });
    const painterOrganization = state.organizations.find((item) => item.id === painter.organizationIds[0]);
    let demoProduct = state.products.find((item) => item.sku === "DEMO-ARTWORK-001");
    if (!demoProduct) {
      demoProduct = {
        id: crypto.randomUUID(),
        organizationId: painter.organizationIds[0],
        sku: "DEMO-ARTWORK-001",
        name: "Peinture de démonstration",
        description: "Produit local réservé aux essais.",
        unitPrice: 25000,
        currency: "XAF",
        status: "ACTIVE",
      };
      state.products.push(demoProduct);
    }
    const admin = upsertUser({
      email: config.bootstrapAdminUsername,
      password: config.bootstrapAdminPassword,
      firstName: "Kernel",
      lastName: "Admin",
      accountType: "BUSINESS",
      organizationCode: platform.code,
      organizationName: platform.longName,
      permissions: [
        "ROLE_PLATFORM_ADMIN",
        "organizations:write",
        "ORGANIZATION_CREATE",
        "ORGANIZATION_WRITE",
        "ROLE_ORGANIZATION_ADMIN",
      ],
      roles: ["ROLE_PLATFORM_ADMIN"],
    });
    admin.mfaEnabled = false;
    const system = upsertUser({
      email: config.systemUserEmail,
      password: config.systemUserPassword,
      firstName: "YowPainter",
      lastName: "System",
      accountType: "SYSTEM",
      organizationCode: platform.code,
      organizationName: platform.longName,
      roles: ["ROLE_SYSTEM"],
      permissions: ["files:read", "notifications:write"],
    });
    persistState();
    return {
      tenantId: config.tenantId,
      platformOrganizationId: platform.id,
      painter: { email: painter.email, userId: painter.id, organizationId: painter.organizationIds[0] },
      demoProduct: { id: demoProduct.id, sku: demoProduct.sku, organizationId: painterOrganization?.id },
      bootstrapAdmin: { email: admin.email, userId: admin.id },
      systemUser: { email: system.email, userId: system.id },
      roles: state.roles.map(({ id, code }) => ({ id, code })),
    };
  }

  function organizationAccess(user) {
    return (user.organizationIds || [])
      .map((id) => state.organizations.find((item) => item.id === id))
      .filter(Boolean)
      .map((organization) => ({
        organizationId: organization.id,
        organizationCode: organization.code,
        shortName: organization.shortName,
        displayName: organization.longName,
        services: organization.services || [],
      }));
  }

  function makeToken(user) {
    const now = Math.floor(Date.now() / 1000);
    const payload = {
      sub: user.id,
      userId: user.id,
      email: user.email,
      preferred_username: user.username,
      actor: user.actorId,
      tid: user.tenantId,
      permissions: [...new Set([...(user.roles || []), ...(user.permissions || [])])],
      organizations: organizationAccess(user).map((item) => item.organizationId),
      adm: false,
      mfa: Boolean(user.mfaEnabled),
      iat: now,
      exp: now + 900,
      iss: "http://kernel-stub",
    };
    const header = { alg: "RS256", typ: "JWT", kid: keyId };
    const unsigned = `${base64url(JSON.stringify(header))}.${base64url(JSON.stringify(payload))}`;
    const signature = crypto.sign("RSA-SHA256", Buffer.from(unsigned), privateKey).toString("base64url");
    return `${unsigned}.${signature}`;
  }

  function makeSession(user) {
    const accessToken = makeToken(user);
    const refreshToken = crypto.randomBytes(32).toString("base64url");
    state.refreshTokens[refreshToken] = user.id;
    persistState();
    return {
      userId: user.id,
      tenantId: user.tenantId,
      actorId: user.actorId,
      username: user.username,
      email: user.email,
      firstName: user.firstName,
      lastName: user.lastName,
      phoneNumber: user.phoneNumber,
      accountStatus: user.accountStatus,
      commercialPlanCode: user.commercialPlanCode,
      onboardingStatus: user.onboardingStatus,
      onboardingStep: user.onboardingStep,
      actorType: user.actorType,
      profilePictureUrl: user.profilePictureUrl,
      locale: user.locale,
      emailVerified: user.emailVerified,
      emailVerifiedAt: user.emailVerifiedAt,
      mfaEnabled: user.mfaEnabled,
      mfaChannel: user.mfaChannel,
      passwordChangeRequired: user.passwordChangeRequired,
      registrationStatus: user.registrationStatus,
      accessToken,
      refreshToken,
      tokenType: "Bearer",
      expiresInSeconds: 900,
      organizations: organizationAccess(user),
      authorities: [...new Set(user.roles || [])],
    };
  }

  function getBearerUser(req) {
    const token = /^Bearer\s+(.+)$/i.exec(req.headers.authorization || "")?.[1];
    if (!token) return null;
    const parts = token.split(".");
    if (parts.length !== 3) return null;
    try {
      const header = JSON.parse(Buffer.from(parts[0], "base64url").toString("utf8"));
      if (header.kid !== keyId || header.alg !== "RS256") return null;
      const valid = crypto.verify(
        "RSA-SHA256",
        Buffer.from(`${parts[0]}.${parts[1]}`),
        publicKey,
        Buffer.from(parts[2], "base64url"),
      );
      if (!valid) return null;
      const claims = JSON.parse(Buffer.from(parts[1], "base64url").toString("utf8"));
      return state.users.find((user) => user.id === claims.sub) || null;
    } catch {
      return null;
    }
  }

  function clientIsValid(req) {
    const clientId = req.headers["x-client-id"];
    const apiKey = req.headers["x-api-key"];
    const bootstrapOnly = req.url?.startsWith("/api/auth/login/mfa")
      || req.url?.startsWith("/api/auth/mfa");
    const acceptedCredentials = bootstrapOnly
      ? config.acceptedBootstrapCredentials
      : [...config.acceptedClientCredentials, ...config.acceptedBootstrapCredentials];
    return acceptedCredentials.some((credential) =>
      constantTimeEqual(clientId, credential.clientId)
      && constantTimeEqual(apiKey, credential.apiKey)
      && constantTimeEqual(req.headers["x-tenant-id"], credential.tenantId));
  }

  function adminIsValid(req) {
    const token = /^Bearer\s+(.+)$/i.exec(req.headers.authorization || "")?.[1];
    return constantTimeEqual(token, config.adminToken);
  }

  function requireClient(req, res) {
    if (clientIsValid(req)) return true;
    apiError(res, 401, "Invalid local Kernel client credentials", "INVALID_CLIENT");
    return false;
  }

  function requireBearerUser(req, res) {
    const user = getBearerUser(req);
    if (!user) {
      apiError(res, 401, "A valid bearer token is required", "UNAUTHORIZED");
      return null;
    }
    return user;
  }

  function requirePlatformAdmin(req, res) {
    const user = requireBearerUser(req, res);
    if (!user) return null;
    const authorities = new Set([...(user.roles || []), ...(user.permissions || [])]);
    if (!authorities.has("ROLE_PLATFORM_ADMIN") && !authorities.has("ROLE_ADMIN")) {
      apiError(res, 403, "Platform administrator permission is required", "FORBIDDEN");
      return null;
    }
    return user;
  }

  function requireMatchingUser(req, res, userId) {
    const user = requireBearerUser(req, res);
    if (!user) return null;
    if (user.id !== userId) {
      apiError(res, 403, "The authenticated user does not match the requested user", "FORBIDDEN");
      return null;
    }
    return user;
  }

  function createOrganization(body, actorId = body.businessActorId || null) {
    const organization = {
      id: crypto.randomUUID(),
      tenantId: config.tenantId,
      businessActorId: actorId,
      code: body.code || crypto.randomUUID(),
      shortName: body.shortName || body.code || "Local organization",
      longName: body.longName || body.shortName || body.code || "Local organization",
      email: body.email || null,
      approved: false,
      status: "PENDING_REVIEW",
      planCode: null,
      services: ["COMMERCE", "PRODUCT", "SALES", "NOTIFICATION"],
    };
    state.organizations.push(organization);
    return organization;
  }

  async function handle(req, res) {
    const url = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
    const pathname = url.pathname;
    const method = req.method || "GET";

    if (method === "GET" && pathname === "/health") {
      return jsonResponse(res, 200, { status: "UP", service: "kernel-stub" });
    }
    if (method === "GET" && pathname === "/.well-known/jwks.json") {
      return jsonResponse(res, 200, { keys: [publicJwk] });
    }
    if (method === "POST" && pathname === "/__admin/seed") {
      if (!adminIsValid(req)) return apiError(res, 401, "Invalid local stub admin token", "UNAUTHORIZED");
      const body = parseJson(await readBody(req));
      const result = seedDefaults();
      if (body && Object.keys(body).length) {
        return apiResponse(res, { ...result, message: "Default seed applied; custom overrides are not supported." });
      }
      return apiResponse(res, result);
    }
    if (pathname.startsWith("/__admin/")) {
      return apiError(res, 404, "Unknown local stub admin endpoint", "NOT_FOUND");
    }
    if (method === "GET" && pathname === "/mock-payment") {
      // Page de paiement simulee : l'application confirme ensuite le statut aupres du kernel.
      res.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
      return res.end("<!doctype html><meta charset=utf-8><title>Paiement simulé</title>"
        + "<body style=\"font-family:sans-serif;text-align:center;padding:4rem 1rem\">"
        + "<h1>Paiement simulé</h1><p>Environnement de test : aucun argent n'est débité.</p>"
        + "<p>Revenez à YowPainter, la confirmation y arrive en quelques secondes.</p></body>");
    }
    if (!pathname.startsWith("/api/")) return apiError(res, 404, "Not found", "NOT_FOUND");
    const publicFileRequest = method === "GET" && pathname.startsWith("/api/public/files/");
    if (!publicFileRequest && !requireClient(req, res)) return;

    if (method === "POST" && pathname === "/api/auth/discover-sign-up-contexts") {
      const body = parseJson(await readBody(req));
      const code = body.organizationCode || config.signupPlatformOrgCode;
      const organization = ensureOrganization({
        code,
        name: code === config.signupPlatformOrgCode ? "YowPainter" : code,
      });
      persistState();
      return apiResponse(res, {
        selectionToken: crypto.randomBytes(24).toString("base64url"),
        expiresInSeconds: 600,
        contexts: [{
          tenantId: config.tenantId,
          organizationId: organization.id,
          organizationCode: organization.code,
          shortName: organization.shortName,
          longName: organization.longName,
          contextId: `local:${organization.id}`,
        }],
      });
    }

    if (method === "POST" && pathname === "/api/auth/sign-up") {
      const body = parseJson(await readBody(req));
      const email = String(body.email || body.username || "").trim().toLowerCase();
      if (!email || !body.password) return apiError(res, 400, "Email and password are required", "INVALID_REQUEST");
      if (findUserByEmail(email)) return apiError(res, 409, "An account with this email already exists", "ACCOUNT_EXISTS");
      const accountType = body.accountType || "PROSPECT";
      const business = String(accountType).toUpperCase() === "BUSINESS";
      const onboarding = body.onboardingData || {};
      const actorId = business ? crypto.randomUUID() : null;
      const organizationCode = business
        ? (onboarding.organizationCode || onboarding.slug || slugify(`${body.firstName}-${body.lastName}`))
        : config.signupPlatformOrgCode;
      const organization = ensureOrganization({
        code: organizationCode,
        name: onboarding.artistName || `${body.firstName || ""} ${body.lastName || ""}`.trim(),
        businessActorId: actorId,
        email,
      });
      if (business) {
        organization.approved = false;
        organization.status = "PENDING_REVIEW";
      }
      if (business && !state.actors.some((actor) => actor.id === actorId)) {
        state.actors.push({
          id: actorId,
          actorId,
          code: organization.code,
          name: onboarding.artistName || `${body.firstName || ""} ${body.lastName || ""}`.trim(),
          businessId: onboarding.slug || organization.code,
          type: body.businessType || "ART",
          role: "OWNER",
          governanceStatus: "PENDING_REVIEW",
        });
      }
      const user = upsertUser({
        email,
        password: body.password,
        firstName: body.firstName,
        lastName: body.lastName,
        accountType,
        actorId,
        organizationCode,
        organizationName: onboarding.artistName,
        permissions: business
          ? ["ROLE_ARTIST", "artworks:read", "artworks:write", "products:read", "products:write"]
          : ["ROLE_BUYER"],
      });
      user.emailVerified = config.autoVerifyEmail;
      user.emailVerifiedAt = config.autoVerifyEmail ? new Date().toISOString() : null;
      user.registrationStatus = config.autoVerifyEmail ? "ACTIVE" : "PENDING_EMAIL";
      user.organizationIds = [organization.id];
      persistState();
      return apiResponse(res, makeSession(user), 201);
    }

    if (method === "POST" && pathname === "/api/auth/login") {
      const body = parseJson(await readBody(req));
      const principal = String(body.principal || body.username || "").trim().toLowerCase();
      const user = findUserByEmail(principal);
      if (!user || !passwordMatches(String(body.password || ""), user.passwordHash)) {
        return apiError(res, 401, "Email or password is invalid", "INVALID_CREDENTIALS");
      }
      if (user.mfaEnabled) {
        const mfaToken = crypto.randomBytes(24).toString("base64url");
        state.mfaChallenges[mfaToken] = user.id;
        persistState();
        return apiResponse(res, {
          mfaToken,
          codePreview: "000000",
          expiresInSeconds: 300,
        });
      }
      return apiResponse(res, makeSession(user));
    }

    if (method === "GET" && pathname === "/api/users/me") {
      const user = getBearerUser(req);
      if (!user) return apiError(res, 401, "A valid bearer token is required", "UNAUTHORIZED");
      return apiResponse(res, profile(user));
    }

    if (method === "POST" && pathname === "/api/auth/refresh") {
      const body = parseJson(await readBody(req));
      const userId = state.refreshTokens[body.refreshToken];
      const user = state.users.find((item) => item.id === userId);
      if (!user) return apiError(res, 401, "Refresh token is invalid or expired", "INVALID_REFRESH_TOKEN");
      delete state.refreshTokens[body.refreshToken];
      return apiResponse(res, makeSession(user));
    }
    if (method === "POST" && pathname === "/api/auth/logout") {
      const body = parseJson(await readBody(req));
      if (body.refreshToken) delete state.refreshTokens[body.refreshToken];
      persistState();
      return apiResponse(res, { loggedOut: true });
    }

    if (method === "POST" && pathname === "/api/auth/email-verification/request") {
      const user = getBearerUser(req);
      if (!user) return apiError(res, 401, "A valid bearer token is required", "UNAUTHORIZED");
      const token = crypto.randomBytes(24).toString("base64url");
      state.verificationTokens[token] = user.id;
      persistState();
      return apiResponse(res, { deliveryMode: "PREVIEW_ONLY", verificationTokenPreview: token });
    }
    if (method === "POST" && pathname === "/api/auth/email-verification/confirm") {
      const body = parseJson(await readBody(req));
      const userId = state.verificationTokens[body.verificationToken];
      const user = state.users.find((item) => item.id === userId);
      if (!user) return apiError(res, 400, "Verification token is invalid or expired", "INVALID_TOKEN");
      delete state.verificationTokens[body.verificationToken];
      user.emailVerified = true;
      user.emailVerifiedAt = new Date().toISOString();
      user.registrationStatus = "ACTIVE";
      persistState();
      return apiResponse(res, makeSession(user));
    }

    if (method === "POST" && pathname === "/api/auth/forgot-password") {
      const body = parseJson(await readBody(req));
      const principal = String(body.principal || "").trim().toLowerCase();
      const user = findUserByEmail(principal);
      if (!user) return apiResponse(res, { principal, matchingAccountCount: 0, selectionToken: null, expiresInSeconds: 0, contexts: [] });
      const selectionToken = crypto.randomBytes(24).toString("base64url");
      const contextId = `reset:${user.id}`;
      state.resetTokens[selectionToken] = { userId: user.id, contextId };
      persistState();
      return apiResponse(res, {
        principal,
        matchingAccountCount: 1,
        selectionToken,
        expiresInSeconds: 600,
        contexts: [{
          contextId,
          tenantId: user.tenantId,
          organizationId: user.organizationIds[0] || null,
          userId: user.id,
          principal: user.email,
          displayName: `${user.firstName} ${user.lastName}`.trim(),
        }],
      });
    }
    if (method === "POST" && pathname === "/api/auth/password-reset/issue") {
      const body = parseJson(await readBody(req));
      const reset = state.resetTokens[body.selectionToken];
      if (!reset || reset.contextId !== body.contextId) {
        return apiError(res, 400, "Password reset context is invalid or expired", "INVALID_CONTEXT");
      }
      const challengeToken = crypto.randomBytes(24).toString("base64url");
      state.resetTokens[challengeToken] = reset.userId;
      persistState();
      return apiResponse(res, {
        deliveryMode: "PREVIEW_ONLY",
        challengeTokenPreview: challengeToken,
        expiresInSeconds: 600,
      });
    }
    if (method === "POST" && pathname === "/api/auth/reset-password") {
      const body = parseJson(await readBody(req));
      const reset = state.resetTokens[body.resetToken];
      const user = state.users.find((item) => item.id === (typeof reset === "string" ? reset : reset?.userId));
      if (!user || !body.newPassword) return apiError(res, 400, "Password reset token is invalid or expired", "INVALID_TOKEN");
      user.passwordHash = hashPassword(String(body.newPassword));
      delete state.resetTokens[body.resetToken];
      persistState();
      return apiResponse(res, { passwordUpdated: true });
    }

    if (method === "POST" && pathname === "/api/auth/login/mfa/confirm") {
      const body = parseJson(await readBody(req));
      const userId = state.mfaChallenges[body.mfaToken];
      const user = state.users.find((item) => item.id === userId);
      if (!user || body.code !== "000000") return apiError(res, 401, "MFA code is invalid", "INVALID_MFA_CODE");
      delete state.mfaChallenges[body.mfaToken];
      return apiResponse(res, { ...makeSession(user), mfaToken: null });
    }
    if (method === "POST" && pathname === "/api/auth/mfa/enable") {
      const user = getBearerUser(req);
      if (!user) return apiError(res, 401, "A valid bearer token is required", "UNAUTHORIZED");
      const challengeToken = crypto.randomBytes(24).toString("base64url");
      state.mfaChallenges[challengeToken] = user.id;
      persistState();
      return apiResponse(res, { challengeToken, codePreview: "000000" });
    }
    if (method === "POST" && pathname === "/api/auth/mfa/confirm") {
      const body = parseJson(await readBody(req));
      const userId = state.mfaChallenges[body.challengeToken];
      const user = state.users.find((item) => item.id === userId);
      if (!user || body.code !== "000000") return apiError(res, 400, "MFA code is invalid", "INVALID_MFA_CODE");
      user.mfaEnabled = true;
      user.mfaChannel = "EMAIL";
      delete state.mfaChallenges[body.challengeToken];
      persistState();
      return apiResponse(res, { enabled: true });
    }

    if (method === "POST" && pathname === "/api/actors/onboarding") {
      const body = parseJson(await readBody(req));
      const user = getBearerUser(req);
      const actorId = user?.actorId || crypto.randomUUID();
      let actor = state.actors.find((item) => item.id === actorId);
      if (actor) {
        actor.code = body.code || actor.code;
        actor.name = body.name || actor.name;
        actor.businessId = body.businessId || actor.businessId;
        actor.type = body.type || actor.type;
        actor.role = body.role || actor.role;
      } else {
        actor = {
          id: actorId,
          actorId,
          code: body.code || slugify(body.name),
          name: body.name || "Local business actor",
          businessId: body.businessId || body.code || null,
          type: body.type || "ART",
          role: body.role || "OWNER",
          governanceStatus: "PENDING_REVIEW",
        };
        state.actors.push(actor);
      }
      if (user) user.actorId = actorId;
      persistState();
      return apiResponse(res, actor, 201);
    }

    if (method === "POST" && pathname === "/api/organizations") {
      const body = parseJson(await readBody(req));
      if (state.organizations.some((item) => item.code.toLowerCase() === String(body.code || "").toLowerCase())) {
        return apiError(res, 409, "Organization code already exists", "ORGANIZATION_EXISTS");
      }
      const organization = createOrganization(body);
      persistState();
      return apiResponse(res, organization, 201);
    }
    if (method === "GET" && pathname === "/api/organizations/search") {
      const query = String(url.searchParams.get("q") || "").toLowerCase();
      return apiResponse(res, state.organizations.filter((item) => item.code.toLowerCase().includes(query)));
    }
    const organizationMatch = /^\/api\/organizations\/([^/]+)\/(approve|commercial-subscriptions)$/.exec(pathname);
    if (method === "POST" && organizationMatch) {
      const organization = state.organizations.find((item) => item.id === organizationMatch[1]);
      if (!organization) return apiError(res, 404, "Organization not found", "NOT_FOUND");
      const body = parseJson(await readBody(req));
      if (organizationMatch[2] === "approve") {
        organization.approved = true;
        organization.status = "APPROVED";
      }
      else organization.planCode = body.planCode || config.defaultPlanCode;
      persistState();
      return apiResponse(res, organization);
    }

    const businessActorGovernanceMatch =
      /^\/api\/administration\/governance\/business-actors(?:\/([^/]+))?$/.exec(pathname);
    if (businessActorGovernanceMatch) {
      if (!requirePlatformAdmin(req, res)) return;
      const businessActorId = businessActorGovernanceMatch[1];
      if (method === "GET" && !businessActorId) {
        const status = url.searchParams.get("status");
        const actors = state.actors
          .map((actor) => ({
            id: actor.id,
            actorId: actor.actorId || actor.id,
            code: actor.code,
            name: actor.name,
            governanceStatus: actor.governanceStatus || "PENDING_REVIEW",
            niu: actor.niu || null,
            tradeRegistryNumber: actor.tradeRegistryNumber || null,
          }))
          .filter((actor) => !status || actor.governanceStatus.toUpperCase() === status.toUpperCase());
        return apiResponse(res, actors);
      }
      if (method === "POST" && businessActorId) {
        const actor = state.actors.find((item) => item.id === businessActorId);
        if (!actor) return apiError(res, 404, "Business actor not found", "NOT_FOUND");
        const body = parseJson(await readBody(req));
        const action = String(body.action || "").toUpperCase();
        if (!["APPROVE", "REJECT"].includes(action)) {
          return apiError(res, 400, "Action must be APPROVE or REJECT", "INVALID_ACTION");
        }
        actor.governanceStatus = action === "APPROVE" ? "APPROVED" : "REJECTED";
        actor.governanceReason = body.reason || null;
        persistState();
        return apiResponse(res, {
          id: actor.id,
          actorId: actor.actorId || actor.id,
          code: actor.code,
          name: actor.name,
          governanceStatus: actor.governanceStatus,
          niu: actor.niu || null,
          tradeRegistryNumber: actor.tradeRegistryNumber || null,
        });
      }
    }

    const organizationGovernanceMatch =
      /^\/api\/administration\/governance\/organizations(?:\/([^/]+))?$/.exec(pathname);
    if (organizationGovernanceMatch) {
      if (!requirePlatformAdmin(req, res)) return;
      const organizationId = organizationGovernanceMatch[1];
      if (method === "GET" && !organizationId) {
        const status = url.searchParams.get("status");
        const organizations = state.organizations
          .map((organization) => ({
            id: organization.id,
            businessActorId: organization.businessActorId,
            code: organization.code,
            shortName: organization.shortName,
            longName: organization.longName,
            status: organization.status || (organization.approved ? "APPROVED" : "PENDING_REVIEW"),
          }))
          .filter((organization) => !status || organization.status.toUpperCase() === status.toUpperCase());
        return apiResponse(res, organizations);
      }
      if (method === "POST" && organizationId) {
        const organization = state.organizations.find((item) => item.id === organizationId);
        if (!organization) return apiError(res, 404, "Organization not found", "NOT_FOUND");
        const body = parseJson(await readBody(req));
        const action = String(body.action || "").toUpperCase();
        if (!["APPROVE", "REJECT"].includes(action)) {
          return apiError(res, 400, "Action must be APPROVE or REJECT", "INVALID_ACTION");
        }
        organization.approved = action === "APPROVE";
        organization.status = action === "APPROVE" ? "APPROVED" : "REJECTED";
        organization.governanceReason = body.reason || null;
        persistState();
        return apiResponse(res, {
          id: organization.id,
          businessActorId: organization.businessActorId,
          code: organization.code,
          shortName: organization.shortName,
          longName: organization.longName,
          status: organization.status,
        });
      }
    }

    if (pathname.startsWith("/api/v1/ratings/")) {
      const userId = url.searchParams.get("userId");
      const entityId = url.searchParams.get("entityId");
      const entityType = url.searchParams.get("entityType") || "APPLICATION";

      if (method === "POST" && pathname === "/api/v1/ratings/rate-application") {
        if (!requireMatchingUser(req, res, userId)) return;
        const score = Number(url.searchParams.get("score"));
        if (!entityId || !Number.isInteger(score) || score < 1 || score > 5) {
          return apiError(res, 400, "A valid entityId and score from 1 to 5 are required", "INVALID_RATING");
        }
        const existing = state.ratings.find((rating) =>
          rating.kind === "score" && rating.userId === userId && rating.entityId === entityId);
        const rating = {
          ...(existing || {}),
          id: existing?.id || crypto.randomUUID(),
          kind: "score",
          userId,
          entityId,
          entityType,
          score,
          feedback: url.searchParams.get("feedback") || null,
          updatedAt: new Date().toISOString(),
        };
        if (existing) Object.assign(existing, rating);
        else state.ratings.push(rating);
        persistState();
        return rawJson(res, 200, "OK");
      }

      if (method === "POST" && pathname === "/api/v1/ratings/like-or-dislike") {
        if (!requireMatchingUser(req, res, userId)) return;
        const rawLike = url.searchParams.get("isLike");
        if (!entityId || !["true", "false"].includes(rawLike)) {
          return apiError(res, 400, "A valid entityId and isLike value are required", "INVALID_RATING");
        }
        const existing = state.ratings.find((rating) =>
          rating.kind === "reaction" && rating.userId === userId
          && rating.entityId === entityId && rating.entityType === entityType);
        if (existing) {
          existing.isLike = rawLike === "true";
          existing.updatedAt = new Date().toISOString();
        } else {
          state.ratings.push({
            id: crypto.randomUUID(),
            kind: "reaction",
            userId,
            entityId,
            entityType,
            isLike: rawLike === "true",
            updatedAt: new Date().toISOString(),
          });
        }
        persistState();
        return rawJson(res, 200, "OK");
      }

      if (method === "GET" && ["/api/v1/ratings/hasLiked", "/api/v1/ratings/hasDisliked"].includes(pathname)) {
        if (!requireMatchingUser(req, res, userId)) return;
        const rating = state.ratings.find((item) =>
          item.kind === "reaction" && item.userId === userId && item.entityId === entityId);
        return rawJson(res, 200, Boolean(rating && (
          pathname.endsWith("/hasLiked") ? rating.isLike : !rating.isLike
        )));
      }

      if (method === "GET" && ["/api/v1/ratings/totalLikes", "/api/v1/ratings/totalDislikes"].includes(pathname)) {
        const likes = pathname.endsWith("/totalLikes");
        const count = state.ratings.filter((rating) =>
          rating.kind === "reaction" && rating.entityId === entityId && rating.isLike === likes).length;
        return rawJson(res, 200, count);
      }

      if (method === "POST" && pathname === "/api/v1/ratings/comments") {
        const body = parseJson(await readBody(req));
        if (!requireMatchingUser(req, res, body.commentByUser)) return;
        if (!body.entityId || !body.content?.trim()) {
          return apiError(res, 400, "entityId and comment content are required", "INVALID_COMMENT");
        }
        const now = new Date().toISOString();
        const comment = {
          id: crypto.randomUUID(),
          content: body.content.trim(),
          commentByUser: body.commentByUser,
          commentByName: body.commentByName || "",
          createdAt: now,
          updatedAt: now,
          entityId: body.entityId,
          entityType: body.entityType || "APPLICATION",
          tenantId: config.tenantId,
        };
        state.comments.push(comment);
        persistState();
        return rawJson(res, 201, comment);
      }

      if (method === "GET" && pathname === "/api/v1/ratings/comments/by-entityId") {
        const comments = state.comments
          .filter((comment) => comment.entityId === entityId)
          .sort((left, right) => right.createdAt.localeCompare(left.createdAt));
        return rawJson(res, 200, comments);
      }

      const commentMatch = /^\/api\/v1\/ratings\/comments\/([^/]+)$/.exec(pathname);
      if (method === "DELETE" && commentMatch) {
        const commentIndex = state.comments.findIndex((comment) => comment.id === commentMatch[1]);
        if (commentIndex < 0) return apiError(res, 404, "Comment not found", "NOT_FOUND");
        state.comments.splice(commentIndex, 1);
        state.commentReplies = state.commentReplies.filter((reply) => reply.commentId !== commentMatch[1]);
        persistState();
        res.writeHead(204);
        return res.end();
      }

      const replyMatch = /^\/api\/v1\/ratings\/comment_replies\/([^/]+)$/.exec(pathname);
      if (method === "POST" && replyMatch) {
        const body = parseJson(await readBody(req));
        if (!requireMatchingUser(req, res, body.replyByUserId)) return;
        if (!state.comments.some((comment) => comment.id === replyMatch[1])) {
          return apiError(res, 404, "Comment not found", "NOT_FOUND");
        }
        if (!body.content?.trim()) return apiError(res, 400, "Reply content is required", "INVALID_REPLY");
        const now = new Date().toISOString();
        const reply = {
          id: crypto.randomUUID(),
          commentId: replyMatch[1],
          content: body.content.trim(),
          replyByUserId: body.replyByUserId,
          replyByName: body.replyByName || "",
          createdAt: now,
          updatedAt: now,
        };
        state.commentReplies.push(reply);
        persistState();
        return rawJson(res, 201, reply);
      }
      if (method === "GET" && replyMatch) {
        return rawJson(res, 200, state.commentReplies
          .filter((reply) => reply.commentId === replyMatch[1])
          .sort((left, right) => left.createdAt.localeCompare(right.createdAt)));
      }
      const deleteReplyMatch = /^\/api\/v1\/ratings\/comment_replies\/([^/]+)$/.exec(pathname);
      if (method === "DELETE" && deleteReplyMatch) {
        const replyIndex = state.commentReplies.findIndex((reply) => reply.id === deleteReplyMatch[1]);
        if (replyIndex < 0) return apiError(res, 404, "Comment reply not found", "NOT_FOUND");
        state.commentReplies.splice(replyIndex, 1);
        persistState();
        res.writeHead(204);
        return res.end();
      }
    }

    if (method === "POST" && pathname === "/api/administration/roles/defaults") {
      const roles = [
        { code: "ORGANIZATION_ADMIN", name: "Organization administrator", scopeType: "ORGANIZATION", permissions: ["organizations:write", "ROLE_ORGANIZATION_ADMIN"] },
        { code: "TENANT_ADMIN", name: "Tenant administrator", scopeType: "TENANT", permissions: ["organizations:write", "ROLE_TENANT_ADMIN"] },
      ];
      for (const role of roles) {
        if (!state.roles.some((item) => item.code === role.code)) {
          state.roles.push({ id: crypto.randomUUID(), tenantId: config.tenantId, ...role });
        }
      }
      persistState();
      return apiResponse(res, state.roles);
    }
    if (method === "GET" && pathname === "/api/administration/roles") return apiResponse(res, state.roles);
    const assignRoleMatch = /^\/api\/administration\/users\/([^/]+)\/roles$/.exec(pathname);
    if (method === "POST" && assignRoleMatch) {
      const body = parseJson(await readBody(req));
      const user = state.users.find((item) => item.id === assignRoleMatch[1]);
      const role = state.roles.find((item) => item.id === body.roleId);
      if (!user || !role) return apiError(res, 404, "User or role not found", "NOT_FOUND");
      user.roles = [...new Set([...(user.roles || []), `ROLE_${role.code}`])];
      user.permissions = [...new Set([...(user.permissions || []), ...(role.permissions || [])])];
      persistState();
      return apiResponse(res, { userId: user.id, roleId: role.id, scopeType: body.scopeType, scopeId: body.scopeId });
    }

    if (method === "POST" && pathname === "/api/files") {
      const buffer = await readBody(req);
      const multipart = parseMultipart(buffer, req.headers["content-type"]);
      const file = {
        id: crypto.randomUUID(),
        organizationId: req.headers["x-organization-id"] || null,
        uploadedByUserId: getBearerUser(req)?.id || null,
        fileName: multipart.fileName,
        contentType: multipart.contentType,
        size: multipart.content.length,
        documentType: url.searchParams.get("documentType") || "OTHER",
        analysisStatus: "CLEAN",
        analysisReason: null,
        contentBase64: multipart.content.toString("base64"),
      };
      state.files.push(file);
      persistState();
      const { contentBase64, ...response } = file;
      return apiResponse(res, response, 201);
    }
    const fileMatch = /^\/api\/files\/([^/]+)(?:\/(signed-url))?$/.exec(pathname);
    if (fileMatch && method === "GET") {
      const file = state.files.find((item) => item.id === fileMatch[1]);
      if (!file) return apiError(res, 404, "File not found", "NOT_FOUND");
      if (fileMatch[2] === "signed-url") {
        const tenant = config.tenantId;
        return apiResponse(res, {
          url: `${config.publicBaseUrl.replace(/\/$/, "")}/api/public/files/${tenant}/${file.id}?signature=local-stub`,
        });
      }
      const content = Buffer.from(file.contentBase64 || "", "base64");
      res.writeHead(200, {
        "content-type": file.contentType || "application/octet-stream",
        "content-length": content.length,
        "content-disposition": `attachment; filename="${encodeURIComponent(file.fileName)}"`,
      });
      return res.end(content);
    }
    if (method === "GET" && pathname.startsWith("/api/public/files/")) {
      const id = pathname.split("/").at(-1);
      const file = state.files.find((item) => item.id === id);
      if (!file) return apiError(res, 404, "File not found", "NOT_FOUND");
      const content = Buffer.from(file.contentBase64 || "", "base64");
      res.writeHead(200, { "content-type": file.contentType || "application/octet-stream", "content-length": content.length });
      return res.end(content);
    }

    if (method === "POST" && pathname === "/api/products") {
      const body = parseJson(await readBody(req));
      const organizationId = body.organizationId || req.headers["x-organization-id"] || null;
      const sku = body.sku || crypto.randomUUID();
      const existing = state.products.find((item) =>
        item.organizationId === organizationId && item.sku === sku);
      if (existing) return apiResponse(res, existing);
      const product = {
        id: crypto.randomUUID(),
        organizationId,
        sku,
        name: body.name || "Local product",
        description: body.description || null,
        unitPrice: body.unitPrice || 0,
        currency: body.currency || "XAF",
        status: body.status || "ACTIVE",
      };
      state.products.push(product);
      persistState();
      return apiResponse(res, product, 201);
    }
    if (pathname === "/api/products" && method === "GET") {
      const organizationId = url.searchParams.get("organizationId");
      return apiResponse(res, state.products.filter((item) => !organizationId || item.organizationId === organizationId));
    }
    const productMatch = /^\/api\/products\/([^/]+)$/.exec(pathname);
    if (productMatch && method === "GET") {
      const product = state.products.find((item) => item.id === productMatch[1]);
      return product ? apiResponse(res, product) : apiError(res, 404, "Product not found", "NOT_FOUND");
    }

    if (method === "POST" && pathname === "/api/sales/orders") {
      const body = parseJson(await readBody(req));
      const order = {
        id: crypto.randomUUID(),
        organizationId: body.organizationId || req.headers["x-organization-id"] || null,
        productId: body.productId || null,
        quantity: body.quantity || 1,
        unitPrice: body.unitPrice || 0,
        totalAmount: Number(body.quantity || 1) * Number(body.unitPrice || 0),
        currency: body.currency || "XAF",
        status: "PENDING",
        orderNumber: body.orderNumber || null,
      };
      state.salesOrders.push(order);
      persistState();
      return apiResponse(res, order, 201);
    }
    if (pathname === "/api/sales/orders" && method === "GET") {
      const organizationId = url.searchParams.get("organizationId");
      return apiResponse(res, state.salesOrders.filter((item) => !organizationId || item.organizationId === organizationId));
    }
    const orderMatch = /^\/api\/sales\/orders\/([^/]+)(?:\/(confirm|cancel))?$/.exec(pathname);
    if (orderMatch && ["GET", "POST"].includes(method)) {
      const order = state.salesOrders.find((item) => item.id === orderMatch[1]);
      if (!order) return apiError(res, 404, "Sales order not found", "NOT_FOUND");
      if (orderMatch[2] && method === "POST") order.status = orderMatch[2] === "confirm" ? "CONFIRMED" : "CANCELLED";
      persistState();
      return apiResponse(res, order);
    }

    if (method === "POST" && pathname === "/api/payments/orders") {
      const body = parseJson(await readBody(req));
      const previous = state.paymentOrders.find((item) => item.idempotencyKey === body.idempotencyKey);
      if (previous) return apiResponse(res, previous);
      const now = new Date().toISOString();
      const order = {
        id: crypto.randomUUID(),
        tenantId: config.tenantId,
        clientId: body.clientId || config.clientId,
        serviceCode: body.serviceCode || "YOWPAINTER",
        idempotencyKey: body.idempotencyKey || crypto.randomUUID(),
        amount: body.amount || 0,
        currency: body.currency || "XAF",
        provider: body.provider || "STUB",
        method: body.method || "MOBILE_MONEY",
        payerReference: body.payerReference || null,
        status: "PENDING",
        providerReference: `stub-${crypto.randomUUID()}`,
        redirectUrl: `${config.publicBaseUrl.replace(/\/$/, "")}/mock-payment`,
        createdAt: now,
        updatedAt: now,
      };
      state.paymentOrders.push(order);
      persistState();
      return apiResponse(res, order, 201);
    }
    const paymentOrderMatch = /^\/api\/payments\/orders\/([^/]+)(?:\/(refresh))?$/.exec(pathname);
    if (paymentOrderMatch && ["GET", "POST"].includes(method)) {
      const order = state.paymentOrders.find((item) => item.id === paymentOrderMatch[1]);
      if (!order) return apiError(res, 404, "Payment order not found", "NOT_FOUND");
      if (paymentOrderMatch[2] === "refresh" && method === "POST") {
        order.status = "SUCCESS";
        order.updatedAt = new Date().toISOString();
      }
      persistState();
      return apiResponse(res, order);
    }

    if (pathname === "/api/paiement" && method === "POST") {
      const body = parseJson(await readBody(req));
      const payment = {
        id: crypto.randomUUID(),
        organizationId: req.headers["x-organization-id"] || null,
        billingDocumentId: body.billingDocumentId || null,
        invoiceId: body.invoiceId || null,
        supplierInvoiceId: body.supplierInvoiceId || null,
        counterpartyThirdPartyId: body.counterpartyThirdPartyId || null,
        reference: body.reference || crypto.randomUUID(),
        amount: body.amount || 0,
        currency: body.currency || "XAF",
        status: "PENDING",
        paidAt: body.paidAt || null,
      };
      state.payments.push(payment);
      persistState();
      return rawJson(res, 201, payment);
    }
    const legacyPaymentMatch = /^\/api\/paiement(?:\/([^/]+))?$/.exec(pathname);
    if (legacyPaymentMatch && method === "GET") {
      const id = legacyPaymentMatch[1];
      return rawJson(res, 200, id ? state.payments.find((item) => item.id === id) || null : state.payments);
    }
    const legacyPaymentFilter = /^\/api\/paiement\/(client|facture)\/([^/]+)$/.exec(pathname);
    if (legacyPaymentFilter && method === "GET") {
      const key = legacyPaymentFilter[1] === "client" ? "counterpartyThirdPartyId" : "invoiceId";
      return rawJson(res, 200, state.payments.filter((item) => item[key] === legacyPaymentFilter[2]));
    }
    if (legacyPaymentMatch && method === "PUT" && legacyPaymentMatch[1]) {
      const body = parseJson(await readBody(req));
      const payment = state.payments.find((item) => item.id === legacyPaymentMatch[1]);
      if (!payment) return apiError(res, 404, "Payment not found", "NOT_FOUND");
      Object.assign(payment, body);
      persistState();
      return rawJson(res, 200, payment);
    }

    if (method === "POST" && pathname === "/api/v1/blockchain/wallets") {
      const body = parseJson(await readBody(req));
      const keys = crypto.generateKeyPairSync("ed25519");
      const publicPem = keys.publicKey.export({ type: "spki", format: "pem" });
      const privatePem = keys.privateKey.export({ type: "pkcs8", format: "pem" });
      const wallet = {
        id: crypto.randomUUID(),
        organizationId: body.organizationId || req.headers["x-organization-id"] || null,
        label: body.label || "Local wallet",
        publicKey: publicPem,
        privateKey: privatePem,
        fingerprint: crypto.createHash("sha256").update(publicPem).digest("hex").slice(0, 32),
        createdAt: new Date().toISOString(),
        active: true,
      };
      state.wallets.push(wallet);
      persistState();
      return apiResponse(res, wallet, 201);
    }
    if (pathname === "/api/v1/blockchain/wallets" && method === "GET") {
      const organizationId = url.searchParams.get("organizationId");
      return apiResponse(res, state.wallets
        .filter((item) => !organizationId || item.organizationId === organizationId)
        .map(({ privateKey, ...item }) => item));
    }
    if (method === "POST" && pathname === "/api/v1/blockchain/crypto/sign") {
      const body = parseJson(await readBody(req));
      try {
        const signature = crypto.sign(
          null,
          Buffer.from(String(body.payload || "")),
          crypto.createPrivateKey(String(body.privateKey || "")),
        ).toString("base64");
        return apiResponse(res, { signature });
      } catch {
        return apiError(res, 400, "A valid local wallet private key is required", "INVALID_PRIVATE_KEY");
      }
    }
    if (method === "POST" && pathname === "/api/v1/blockchain/transactions") {
      const body = parseJson(await readBody(req));
      const transaction = {
        id: crypto.randomUUID(),
        organizationId: body.organizationId || req.headers["x-organization-id"] || null,
        chainCode: body.chainCode || "LOCAL",
        transactionType: body.transactionType || "EVENT",
        sourceService: body.sourceService || "YOWPAINTER",
        sourceReference: body.sourceReference || null,
        payloadHash: body.payloadHash || crypto.createHash("sha256").update(String(body.payload || "")).digest("hex"),
        senderFingerprint: body.senderPublicKey
          ? crypto.createHash("sha256").update(String(body.senderPublicKey)).digest("hex").slice(0, 32)
          : null,
        transactionHash: crypto.randomBytes(32).toString("hex"),
        status: "MINED",
        blockId: crypto.randomUUID(),
        blockHeight: state.transactions.length + 1,
        createdAt: new Date().toISOString(),
        minedAt: new Date().toISOString(),
      };
      state.transactions.push(transaction);
      persistState();
      return apiResponse(res, transaction, 201);
    }
    if (pathname === "/api/v1/blockchain/transactions" && method === "GET") {
      const organizationId = url.searchParams.get("organizationId");
      const chainCode = url.searchParams.get("chainCode");
      return apiResponse(res, state.transactions.filter((item) =>
        (!organizationId || item.organizationId === organizationId) && (!chainCode || item.chainCode === chainCode)));
    }
    if (pathname === "/api/v1/blockchain/validate" && method === "GET") {
      return apiResponse(res, {
        chainCode: url.searchParams.get("chainCode") || "LOCAL",
        valid: true,
        blockCount: state.transactions.length ? 1 : 0,
        transactionCount: state.transactions.length,
        latestBlockHash: state.transactions.at(-1)?.transactionHash || null,
        validationErrors: [],
      });
    }

    if (method === "POST" && pathname === "/api/notifications/deliveries") {
      const body = parseJson(await readBody(req));
      const delivery = {
        id: crypto.randomUUID(),
        tenantId: config.tenantId,
        organizationId: req.headers["x-organization-id"] || null,
        recipientUserId: body.recipientUserId || null,
        recipientAddress: body.recipientAddress || null,
        channel: body.channel || "WEBSOCKET",
        templateCode: body.templateCode || null,
        subject: body.subject || "",
        body: body.body || "",
        variables: body.variables || {},
        metadata: body.metadata || {},
        status: "SENT",
        requestedAt: new Date().toISOString(),
        sentAt: new Date().toISOString(),
      };
      state.notifications.push(delivery);
      persistState();
      return apiResponse(res, delivery, 201);
    }
    if (method === "GET" && pathname === "/api/notifications/deliveries") {
      return rawJson(res, 200, state.notifications);
    }

    return apiError(res, 404, `No local Kernel stub route for ${method} ${pathname}`, "NOT_IMPLEMENTED");
  }

  function profile(user) {
    const {
      passwordHash,
      ...details
    } = {
      ...user,
      organizations: organizationAccess(user),
    };
    return details;
  }

  const server = http.createServer((req, res) => {
    handle(req, res).catch((error) => {
      const status = Number(error.statusCode) || 500;
      if (status >= 500) console.error(`[kernel-stub] ${req.method} ${req.url}:`, error);
      if (!res.headersSent) apiError(res, status, error.message || "Internal stub error", status === 500 ? "STUB_INTERNAL_ERROR" : "INVALID_REQUEST");
      else res.destroy(error);
    });
  });

  return { server, state, config, seedDefaults };
}

if (require.main === module) {
  const { server, config, seedDefaults } = createKernelStubServer(standaloneEnvironment());
  const seed = seedDefaults();
  server.listen(config.port, config.host, () => {
    console.log(`[kernel-stub] seeded test painter: ${seed.painter.email}`);
    console.log(`[kernel-stub] listening on ${config.host}:${config.port}`);
  });
}

module.exports = { createKernelStubServer, standaloneEnvironment };

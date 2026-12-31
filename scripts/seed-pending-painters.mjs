#!/usr/bin/env node
// Inscrit des peintres de demonstration EN ATTENTE de validation par le super admin.
// Ce sont de grands peintres disparus : comptes de test locaux uniquement, jamais en production.
// Prerequis : PostgreSQL (docker), kernel-stub et backend demarres avec
// KSM_KERNEL_AUTO_PROVISION_ARTISTS=false (sinon les comptes sont actives d'office).
//
//   node scripts/seed-pending-painters.mjs
//
// Variables optionnelles : BACKEND_URL (defaut http://localhost:8090), PAINTER_PASSWORD,
// POSTGRES_DB (defaut : celle du conteneur).
import { execFileSync } from "node:child_process";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const backend = process.env.BACKEND_URL || "http://localhost:8090";
const password = process.env.PAINTER_PASSWORD || "PainterLocal123!";

if (!["localhost", "127.0.0.1"].includes(new URL(backend).hostname)) {
    console.error("Refus : ces comptes de demonstration ne sont destines qu'a un backend local.");
    process.exit(1);
}

const painters = [
    ["Léonard", "de Vinci", "leonard-de-vinci", "Florence", "Huile,Portrait,Sfumato",
        "Peintre, ingénieur et savant de la Renaissance italienne (1452-1519). Auteur de La Joconde et de La Cène, maître du sfumato."],
    ["Artemisia", "Gentileschi", "artemisia-gentileschi", "Rome", "Huile,Clair-obscur,Peinture d'histoire",
        "Peintre baroque italienne (1593-vers 1656), première femme admise à l'Académie du dessin de Florence. Auteure de Judith décapitant Holopherne."],
    ["Johannes", "Vermeer", "johannes-vermeer", "Delft", "Huile,Scène de genre,Lumière",
        "Peintre néerlandais (1632-1675), célèbre pour ses intérieurs baignés de lumière, dont La Jeune Fille à la perle et La Laitière."],
    ["Claude", "Monet", "claude-monet", "Giverny", "Huile,Paysage,Impressionnisme",
        "Peintre français (1840-1926), fondateur de l'impressionnisme. Impression, soleil levant et la série des Nymphéas."],
    ["Berthe", "Morisot", "berthe-morisot", "Paris", "Huile,Aquarelle,Impressionnisme",
        "Peintre française (1841-1895), membre fondatrice du groupe impressionniste. Auteure du Berceau."],
    ["Paul", "Cézanne", "paul-cezanne", "Aix-en-Provence", "Huile,Nature morte,Paysage",
        "Peintre français (1839-1906), dont la construction par la couleur a ouvert la voie au cubisme. La Montagne Sainte-Victoire."],
    ["Vincent", "van Gogh", "vincent-van-gogh", "Arles", "Huile,Paysage,Empâtement",
        "Peintre néerlandais (1853-1890), à la touche épaisse et aux couleurs intenses. La Nuit étoilée, Les Tournesols."],
    ["Frida", "Kahlo", "frida-kahlo", "Coyoacán", "Huile,Autoportrait",
        "Peintre mexicaine (1907-1954), connue pour ses autoportraits mêlant vie intime et culture mexicaine. Les Deux Fridas."],
];

const emailOf = (slug) => `${slug}@yowpainter.test`;
const sqlText = (value) => `'${value.replaceAll("'", "''")}'`;

let failures = 0;
const updates = [];
for (const [firstName, lastName, slug, location, specialties, bio] of painters) {
    const email = emailOf(slug);
    const response = await fetch(`${backend}/api/auth/register`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            firstName, lastName, email, password, role: "ROLE_ARTIST",
            artistName: `${firstName} ${lastName}`, slug, paintingInfo: bio,
        }),
    });
    const body = await response.json().catch(() => ({}));
    if (response.ok) {
        console.log(`+ ${email} inscrit`);
    } else if (/existe deja/i.test(body.message || "")) {
        console.log(`= ${email} deja present`);
    } else {
        failures += 1;
        console.error(`! ${email} : ${response.status} ${body.message || ""}`);
        continue;
    }
    // L'inscription ne collecte pas ces champs : on complete le dossier que l'admin examinera.
    updates.push(
        `UPDATE public.app_user SET bio = ${sqlText(bio)} WHERE email = ${sqlText(email)};`,
        `UPDATE public.artist SET location = ${sqlText(location)}, specialties = ${sqlText(specialties)} `
            + `WHERE id = (SELECT id FROM public.app_user WHERE email = ${sqlText(email)});`,
    );
}

if (updates.length > 0) {
    const database = process.env.POSTGRES_DB || "";
    execFileSync("docker", [
        "compose", "--env-file", join(root, ".env.local"), "-f", join(root, "docker-compose.yml"),
        "exec", "-T", "db", "sh", "-c",
        'exec psql --quiet --set ON_ERROR_STOP=1 --username="$POSTGRES_USER" --dbname="${1:-$POSTGRES_DB}"',
        "sh", database,
    ], { input: `BEGIN;\n${updates.join("\n")}\nCOMMIT;\n`, stdio: ["pipe", "inherit", "inherit"] });
}

const emails = painters.map((p) => sqlText(emailOf(p[2])));
console.log(`\n${updates.length / 2}/${emails.length} dossiers completes. Validation : /fr/admin/login`);
process.exit(failures > 0 ? 1 : 0);

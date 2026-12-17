import ratelimit from "ratelimit.js";

const IP = "203.0.113.9";
const POR_IP = "ip:" + IP;

function base64url(texto) {
    return Buffer.from(texto)
        .toString("base64")
        .replace(/\+/g, "-")
        .replace(/\//g, "_")
        .replace(/=+$/, "");
}

function token(payload) {
    const cuerpo = typeof payload === "string" ? payload : JSON.stringify(payload);
    return base64url('{"alg":"none","typ":"JWT"}') + "." + base64url(cuerpo) + ".firma";
}

const casos = [
    ["sin header", undefined, POR_IP],
    ["header vacio", "", POR_IP],
    ["otro esquema", "Basic abc", POR_IP],
    ["bearer en minusculas", "bearer " + token({ sub: "7" }), "u:7"],
    ["espacios extra", "Bearer   " + token({ sub: "7" }), "u:7"],
    ["dos segmentos", "Bearer a.b", POR_IP],
    ["cuatro segmentos", "Bearer a.b.c.d", POR_IP],
    ["base64 invalido", "Bearer x.$$$.y", POR_IP],
    ["payload no JSON", "Bearer x." + base64url("no-json") + ".y", POR_IP],
    ["payload null", "Bearer x." + base64url("null") + ".y", POR_IP],
    ["sin sub", "Bearer " + token({ rol: "DONANTE" }), POR_IP],
    ["sub nulo", "Bearer " + token({ sub: null }), POR_IP],
    ["sub vacio", "Bearer " + token({ sub: "   " }), POR_IP],
    ["sub booleano", "Bearer " + token({ sub: true }), POR_IP],
    ["sub objeto", "Bearer " + token({ sub: { id: 1 } }), POR_IP],
    ["sub de 64", "Bearer " + token({ sub: "a".repeat(64) }), "u:" + "a".repeat(64)],
    ["sub de 65", "Bearer " + token({ sub: "a".repeat(65) }), POR_IP],
    ["sub numerico", "Bearer " + token({ sub: 42 }), "u:42"],
    ["header enorme", "Bearer " + "a".repeat(9000), POR_IP],
];

let fallos = 0;
for (let i = 0; i < casos.length; i++) {
    const nombre = casos[i][0];
    const authorization = casos[i][1];
    const esperado = casos[i][2];
    const obtenido = ratelimit.claveParaToken(authorization, IP);
    if (obtenido !== esperado) {
        fallos++;
        console.error(nombre + ": esperado " + esperado + ", obtenido " + obtenido);
    } else {
        console.log(nombre + ": " + obtenido);
    }
}

if (fallos > 0) {
    throw new Error(fallos + " casos fallaron");
}
console.log(casos.length + " casos OK");

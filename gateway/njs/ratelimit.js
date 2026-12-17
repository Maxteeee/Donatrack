const MAX_AUTH_HEADER = 8192;
const MAX_SUB_LENGTH = 64;

function claveParaToken(authorization, ip) {
    const porIp = "ip:" + (ip || "desconocida");
    if (typeof authorization !== "string" || authorization.length === 0) {
        return porIp;
    }
    if (authorization.length > MAX_AUTH_HEADER) {
        return porIp;
    }

    const bearer = /^Bearer\s+(.+)$/i.exec(authorization);
    if (bearer === null) {
        return porIp;
    }

    const partes = bearer[1].split(".");
    if (partes.length !== 3 || !/^[A-Za-z0-9_-]+$/.test(partes[1])) {
        return porIp;
    }

    let payload;
    try {
        payload = JSON.parse(Buffer.from(partes[1], "base64url").toString("utf8"));
    } catch (e) {
        return porIp;
    }

    if (payload === null || typeof payload !== "object") {
        return porIp;
    }

    const sub = payload.sub;
    if (typeof sub !== "string" && typeof sub !== "number") {
        return porIp;
    }

    const texto = String(sub).trim();
    if (texto.length === 0 || texto.length > MAX_SUB_LENGTH) {
        return porIp;
    }

    return "u:" + texto;
}

function clave(r) {
    try {
        return claveParaToken(r.headersIn.Authorization, r.remoteAddress);
    } catch (e) {
        return "ip:" + (r.remoteAddress || "desconocida");
    }
}

export default { clave, claveParaToken };

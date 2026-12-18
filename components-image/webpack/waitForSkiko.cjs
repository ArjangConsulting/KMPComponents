module.exports = function (source) {
    return `import { awaitSkiko as skikoReady } from "../kotlin/skiko.mjs";
        await skikoReady;
        ${source}`;
};

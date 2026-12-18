config.webpack.module.rules.push({
    test: /static[/\\]load\.mjs$/,
    loader: require("path").resolve(config.basePath, "../../../../components-image/webpack/waitForSkiko.cjs"),
});

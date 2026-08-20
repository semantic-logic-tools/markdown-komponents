This is a pure Kotlin/JS project.

* [/src/main/kotlin](./src/main/kotlin) contains the Kotlin source, compiled to JavaScript for the browser.

### Running the app

```shell
./gradlew jsBrowserDevelopmentRun
```

This starts a dev server with the compiled app.

### Building for production

```shell
./gradlew jsBrowserProductionWebpack
```

---

Learn more about [Kotlin/JS](https://kotlinlang.org/docs/js-overview.html)…


### Publishing

```shell
./gradlew jsBrowserProductionWebpack
```

```shell
cd build/dist/js/productionLibrary
```

```shell
npm login
```

```shell
npm publish
```

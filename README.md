# Java 17 through 25 in tests

This Spring Boot 4.0.5 project uses Java 25, Gradle Kotlin DSL and JUnit Jupiter. The application is a minimal non-web Spring context. Each lesson runs independently of Spring. Only ApplicationTest starts the context.

## Run the lessons

On macOS with JDKs 17, 20, 21 and 25 installed, run the full suite from this directory.

```sh
./test-all-macos.sh clean build
```

On any platform with JDK 25, use the Gradle wrapper. Set JAVA17_HOME, JAVA20_HOME and JAVA21_HOME to the older JDK directories to include all historical preview lessons. Each is skipped if its variable is missing. The wrapper uses Java 25 for compilation and the test worker. The older JDKs launch isolated source files.

```sh
./gradlew test
./gradlew test --tests 'lab.Java21Test'
./gradlew test --tests 'lab.Java25Test.primitivePatternsCheckRepresentability'
./gradlew bootRun
```

Open [the HTML report](build/reports/tests/test/index.html) after running tests. Use Gradle as the IDE test runner so preview and incubator flags apply. The warnings about these features are expected. The application itself uses neither flag. LegacyAccess also intentionally generates warnings about APIs marked for removal. RuntimeTest targets HotSpot 25.

## Learning path

Read a test, predict its assertions, then change one input and rerun it. The checklist follows the JEPs delivered in Java 17 through 25. It covers release JEPs and selected library additions. Internal JVM changes and platform ports are identified separately. Unless a lesson explicitly launches another JDK, it shows the Java 25 form of the feature.

[VectorTest](src/test/java/lab/VectorTest.java) covers masks and reductions shared by the incubator revisions in 18, 19, 20, 22, 23 and 24 (JEPs 417, 426, 438, 460, 469 and 489). Try changing the input length to a multiple of four and watch the last mask.

### [OpenJDK 17](https://openjdk.org/projects/jdk/17/)

Start in [Java17Test](src/test/java/lab/Java17Test.java). Try adding a third payment record without editing the permits clause. Read the compiler diagnostic, then add the record to the clause and update the assertion.

| JEP | What to observe |
| --- | --- |
| 306, 356 | Floating-point overflow depends on evaluation order. A seeded random generator replays a sequence. |
| 403, 409, 415 | Reflection respects module boundaries, sealed types restrict subtypes and a stream filter rejects a serialized class. |
| 406 | Compare [the original guarded switch](src/test/resources/examples/Switch17.java) with the Java 21 when clause. |
| 412, 414 | Java21Test demonstrates native memory lifetime with the finalized API. Java17Test adds four integer lanes with the incubating Vector API. |
| 398, 407, 410, 411 | [RuntimeTest](src/test/java/lab/RuntimeTest.java) checks Applet and SecurityManager deprecation metadata and the absence of RMI activation and the old experimental compiler modules. |
| 382, 391 | Metal rendering and the Apple Silicon port depend on macOS. A headless test cannot demonstrate rendering. Use `java -XshowSettings:properties -version` to inspect os.arch on a Mac. |

### [OpenJDK 18](https://openjdk.org/projects/jdk/18/)

[Java18Test](src/test/java/lab/Java18Test.java) starts a loopback server over a temporary folder. Change the requested filename and compare the 200 and 404 responses.

| JEP | What to observe |
| --- | --- |
| 400, 408, 413 | Check UTF-8 byte length, serve a file and render a Javadoc snippet. |
| 416, 418 | Invoke a method reflectively and test an in-memory address resolver. The reflection test checks the public contract. The method-handle implementation is internal. |
| 419, 420, 421 | See Java19Test for foreign memory slices. Match null in a switch and inspect finalization deprecation metadata. |

### [OpenJDK 19](https://openjdk.org/projects/jdk/19/)

[Java19Test](src/test/java/lab/Java19Test.java) combines a record pattern and a guard (405, 427). Change the order quantity to one to reach the second branch. Explore shared memory slices (424), virtual thread factories (425), structured task results (428) and completed futures. The Linux RISC-V port (422) requires that platform.

### [OpenJDK 20](https://openjdk.org/projects/jdk/20/)

[Java20Test](src/test/java/lab/Java20Test.java) compares scoped data in independent and structured virtual threads (429, 436, 437). Try replacing a confined arena with a shared arena in the thread ownership test (434). Generic record patterns infer component types (432, 433). [Loop20](src/test/resources/examples/Loop20.java) runs on JDK 20 because record patterns in enhanced for loops disappeared in 21.

### [OpenJDK 21](https://openjdk.org/projects/jdk/21/)

Open [Java21Test](src/test/java/lab/Java21Test.java). Change addFirst to addLast on the reversed view. Predict which end of the original list changes.

| JEP | What to observe |
| --- | --- |
| 430, 445 | [Template21](src/test/resources/examples/Template21.java) combines an unnamed class with string interpolation. String templates were withdrawn. [LauncherTest](src/test/java/lab/LauncherTest.java) runs this file on JDK 21. |
| 431, 440, 441, 443 | Explore ordered collections, nested record patterns, guarded switch cases and discarded components. |
| 442, 448 | Closing an arena invalidates memory access. The vector lesson in Java17Test uses the later incubator revision. |
| 444, 446, 453 | Start with virtual threads, then follow scoped bindings and task lifetimes in Java25Test. |
| 452 | Sender and receiver obtain matching secrets through key encapsulation. |
| 439, 451 | RuntimeTest starts separate JVMs with ZGC and with dynamic agent loading disabled. Java 21 introduced generational ZGC as an option and warned on dynamic agent loading. |
| 449 | The Windows 32-bit x86 port was deprecated for removal. This is a platform lifecycle change. |

### [OpenJDK 22](https://openjdk.org/projects/jdk/22/)

[Java22Test](src/test/java/lab/Java22Test.java) groups five items into batches. Change the window size to three and predict the last batch.

| JEP | What to observe |
| --- | --- |
| 423 | RuntimeTest can select G1. Region pinning during JNI critical sections requires a native workload to observe. |
| 447, 454, 456 | Validate before super, inspect a native string terminator and discard unused components. |
| 457, 461 | Read record accessors from class bytes and gather fixed windows. |
| 458, 463 | Launch [Receipt](src/test/resources/examples/Receipt.java) and let the launcher discover Tax.java. |
| 459 | [Format21](src/test/resources/examples/Format21.java) uses the formatted template syntax shared with JDK 21. It runs on 21, as JDK 22 is unavailable here. |
| 462, 464 | A scoped binding remains available to the parent after child failure. |

### [OpenJDK 23](https://openjdk.org/projects/jdk/23/)

[Java23Test](src/test/java/lab/Java23Test.java) shows how a primitive pattern handles the first integer that cannot be represented exactly as a float. Compare the sliding windows with Java22Test's batches.

| JEP | What to observe |
| --- | --- |
| 455, 466, 467, 473 | Test a narrowing conversion, parse a superclass, render Markdown documentation and gather overlapping windows. |
| 471, 474 | Check Unsafe deprecation metadata. RuntimeTest checks for young-generation ZGC workers. Generational mode became the default in 23. |
| 476, 477, 482 | Import java.base, revisit Receipt.java for an instance main method and set a field before the superclass constructor reads it. |
| 480, 481 | Nested task scopes inherit the nearest scoped binding. |

### [OpenJDK 24](https://openjdk.org/projects/jdk/24/)

[Java24Test](src/test/java/lab/Java24Test.java) runs [Monitor](src/test/resources/examples/Monitor.java) with one carrier thread. The first virtual thread waits inside a synchronized block. The second must run on the same carrier to release it.

| JEP | What to observe |
| --- | --- |
| 404, 450, 490 | RuntimeTest selects generational Shenandoah and compact headers and checks the warning for the obsolete ZGC selector. |
| 472, 486, 498 | Child JVMs opt into denial for native loading and legacy memory access. The security manager can no longer be set. |
| 475 | G1 late barrier expansion is a compiler optimization. Selecting G1 does not measure it. |
| 478, 496, 497 | Derive context-specific keys, encapsulate a shared secret with ML-KEM and verify an ML-DSA signature. |
| 479, 501 | Windows x86-32 was removed and the remaining 32-bit x86 port was marked for removal. These changes concern platform availability. |
| 483, 484, 485 | RuntimeTest trains and opens an AOT cache. Build and verify class bytes, then compare scan and fold. |
| 487, 488, 491, 499 | Race tasks with scoped data, switch on a long and release a carrier while holding a monitor. |
| 492, 494, 495 | Revisit the early field assignment in Java23Test, the module import in Java24Test and the compact Receipt source. |
| 493 | Run `"$JAVA_HOME/bin/jlink" --help` and check Capabilities. Linking directly from a runtime image requires a supporting JDK build. This machine's Corretto 25 reports it disabled. |

### [OpenJDK 25](https://openjdk.org/projects/jdk/25/)

Open [Java25Test](src/test/java/lab/Java25Test.java). Try -128 and -129 in the primitive pattern test. Move the task scope outside the scoped binding and investigate what happens when forking.

| JEP | What to observe |
| --- | --- |
| 470, 510 | Round-trip an encoded public key and reproduce a [published HKDF test vector](https://www.rfc-editor.org/rfc/rfc5869#appendix-A.1). |
| 502, 505, 506 | Initialize a value once, propagate scoped data to child tasks and observe failure at join. |
| 507, 508 | Primitive patterns check exact conversions. Java17Test uses the tenth Vector API incubator. |
| 511, 512, 513 | Import a module, run [a compact source file](src/test/resources/examples/Hello.java) and validate constructor inputs before calling super. |
| 509, 518, 520 | Java25Test checks JFR event registration. Actual CPU-time profiling requires Linux support. Cooperative sampling changes how the JVM captures stacks and needs profiling to evaluate. |
| 519, 521 | RuntimeTest checks startup flags for compact object headers and generational Shenandoah. Unsupported VM options may skip individual checks. Startup checks do not measure performance. |
| 503 | The remaining 32-bit x86 port was removed. |
| 514, 515 | The JVM can train an ahead-of-time cache in one command and store method profiles for later optimization. Try the experiment below with JDK 25. |

After building, run these commands from the project root. Keep the JDK and class path identical between runs. Inspect the second run's log for cache loading. Startup times vary between runs.

```sh
java -XX:AOTCacheOutput=build/lesson.aot -jar build/libs/java-version-1.0.0.jar
java -XX:AOTCache=build/lesson.aot -Xlog:aot -jar build/libs/java-version-1.0.0.jar
```

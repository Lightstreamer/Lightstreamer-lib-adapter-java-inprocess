# Lightstreamer Java In-Process Adapter SDK v9+

This project includes the source code of the Lightstreamer Java In-process Adapter API specification.
This resource is needed to write Data Adapters and Metadata Adapters for Lightstreamer Server (also referred to as Lightstreamer Broker from a high-level architectural viewpoint) in Java. The adapters will run in-process with the Lightstreamer Server.
Each Lightstreamer session requires the presence of an Adapter Set, which is made up of one Metadata Adapter and one or multiple Data Adapters. Multiple Adapter Sets can be plugged onto Lightstreamer Server.
Please refer to [General Concepts](https://lightstreamer.com/docs/ls-server/latest/General%20Concepts.pdf) document for further details about the role of the Adapters in Lightstreamer.

![architecture](docs/images/architecture.png)

Since version 9, the Java interface has been completely redefined, with different package names and classes, to follow a different approach, object-based rather than callback-based.
To avoid confusion between the two kinds of interfaces, we will refer to Java In-Process Adapter SDK since version 9 also as the Java In-Process Adapter SDK v9+.

## Configuration

Each Adapter Set is defined by a configuration file called `adapters.xml` placed in a specific subfolder of `/adapters`. Please refer to [the provided template of adapters.xml](https://lightstreamer.com/docs/ls-server/latest/inprocess_adapter_conf_template/adapters.xml) for a complete description of all the parameters configurable for an Adapter Set.

## Compatibility

The library is compatible with Lightstreamer Server since 8.0.0-alpha1.

For a version of this library compatible with earlier versions of Lightstreamer Server see [this tag](https://github.com/Lightstreamer/Lightstreamer-lib-adapter-java-inprocess/tree/8.1.0).

The source code is compatible with Java compiler since JDK 8.

## Using the API

The compiled library is available from the Maven Central Repository.
Hence, to setup your development environment, just add the following dependency to your pom.xml:

```xml
<dependency>
    <groupId>com.lightstreamer</groupId>
    <artifactId>ls-adapter-inprocess</artifactId>
    <version>9.0.0-alpha1</version>
    <classifier>v9plus</classifier>
</dependency>
```

To avoid confusion with previous versions of the SDK, the v9+ artifacts are addressed with the "v9plus" classifier.
The same library is also published as the main artifact (without classifier), hence the `<classifier>` element can also be omitted.
The library is compatible with Java runtime since JDK 17.

## Build

To build your own version of the Java In-process Adapter library, you have two options:
either use [Maven](https://maven.apache.org/) (or other build tools) to take care of dependencies and building (recommended) or gather the necessary jars yourself and build it manually.
For the sake of simplicity only the Maven case is detailed here.
As an alternative, you can use a build tool of choice (e.g. Gradle, Ivy, etc.) by converting the provided pom.xml file.

### Maven
You can easily build this library using Maven through the pom.xml file located in the root folder of this project.
The default option for the Java runtime is JDK 17, as it is the minimum runtime requirement for Lightstreamer Server 8.0.

Assuming Maven is installed and available in your path you can build the library by running

```sh
 mvn package
```

## Documentation

- [Getting Started](docs/getting-started.md) — set up and run your first adapter
- [Architecture Overview](docs/architecture-overview.md) — key concepts and interface relationships
- [Data Adapter Guide](docs/data-adapter-guide.md) — publishing modes, snapshots, update delivery
- [Metadata Adapter Guide](docs/metadata-adapter-guide.md) — authentication, authorization, MPN support
- [Threading and Async](docs/threading-and-async.md) — concurrency model and `CompletionStage` patterns
- [Migration from v8](docs/migration-from-v8.md) — upgrading from the previous SDK version

## External Links

- [Maven repository](https://mvnrepository.com/artifact/com.lightstreamer/ls-adapter-inprocess)

- [API Reference](https://lightstreamer.com/api/ls-adapter-inprocess/9.0.0-alpha1/)

## Support

For questions and support please use the [Official Forum](https://forum.lightstreamer.com/). The issue list of this page is **exclusively** for bug reports and feature requests.

## License

[Apache 2.0](https://opensource.org/licenses/Apache-2.0)

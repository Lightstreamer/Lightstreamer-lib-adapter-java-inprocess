# Lightstreamer Java In-Process Adapter SDK
 
This project includes the source code of the Lightstreamer Java In-process Adapter API specification.
This resource is needed to write Data Adapters and Metadata Adapters for Lightstreamer Server in Java. The adapters will run in process with the Lightstreamer Server.
Each Lightstreamer session requires the presence of an Adapter Set, which is made up of one Metadata Adapter and one or multiple Data Adapters. Multiple Adapter Sets can be plugged onto Lightstreamer Server.
Please refer to [General Concepts](https://lightstreamer.com/docs/ls-server/latest/General%20Concepts.pdf) document for further details about the role of the Adapters in Lightstreamer.

![architecture](architecture.png)

## Configuration

Each Adapter Set is defined by a configuration file called `adapters.xml` placed in a specific subfolder of `/adapters`. Please refer to the WELCOME Adapter Set pre-installed in the factory download of Lightstreamer as a reference of Adapters deploy and to [the provided template of adapters.xml](https://lightstreamer.com/docs/ls-server/latest/inprocess_adapter_conf_template/adapters.xml) for a complete description of all the parameters configurable for an Adapter Set.

In case you want to use Eclipse for developing and running your own Adapter Set, please refer to the instructions provided in this [thread](https://forum.lightstreamer.com/d/4875-developing-running-an-adapter-set-using-eclipse-java/24) of our [Java Adapter API](https://forum.lightstreamer.com/t/adapter-api?q=6-java-adapter-api) support forum.

## Compatibility

The library is compatible with Lightstreamer Server since 7.4.8.

For a version of this library compatible with earlier versions of Lightstreamer Server see [this tag](https://github.com/Lightstreamer/Lightstreamer-lib-adapter-java-inprocess/tree/v7.4.1).

The source code is compatible with Java compiler since JDK 8.

## Using the API

The compiled library is available from the Maven Central Repository.
Hence, to setup your development environment, just add the following dependency to your pom.xml:

```xml
<dependency>
    <groupId>com.lightstreamer</groupId>
    <artifactId>ls-adapter-inprocess</artifactId>
    <version>8.1.0</version>
</dependency>
```

The library is compatible with Java runtime since JDK 8.

### LiteralBasedProvider Metadata Adapter

This project includes a simple full implementation of Metadata Adapter in Java, <b>LiteralBasedProvider</b>, made available as sample for inspiration and/or extension.

The [LiteralBasedProvider](https://github.com/Lightstreamer/Lightstreamer-lib-adapter-java-inprocess/tree/master/src/main/java/com/lightstreamer/adapters/metadata) extends the [MetadataProviderAdapter](https://lightstreamer.com/sdks/ls-adapter-inprocess/8.1.0/api/com/lightstreamer/interfaces/metadata/MetadataProviderAdapter.html) abstract class (which in turn implements the MetadataProvider interface). It is used in many Lightstreamer examples and demos, in combination with different Data Adapters and Clients.
It is also useful when developing proof of concepts and prototypes, where the main focus is on the Data Adapter.

#### Configure the LiteralBasedProvider Metadata Adapter

The following code snippet shows an example of `adapters.xml` configuration of the LiteralBasedProvider Metadata provider and its properties:

```xml
  <!-- Mandatory. Define the Metadata Provider. -->
  <metadata_provider>
    <!-- Mandatory. Java class name of the adapter. -->
    <adapter_class>com.lightstreamer.adapters.metadata.LiteralBasedProvider</adapter_class>

    <!-- Optional. List of initialization parameters specific for the adapter. -->

    <!-- Optional (specific for adapters that inherit from
             com.lightstreamer.adapters.metadata.LiteralBasedProvider).
             Define values to be returned in getAllowedMaxBandwidth(),
             getAllowedMaxItemFrequency(), getAllowedBufferSize() and
             getDistinctSnapshotLength() methods, for any User and Item
             supplied and optional comma-separated list of User names
             to be allowed by the notifyUser() method.
             See LiteralBasedProvider javadoc. -->
     <!--
    <param name="max_bandwidth">40</param>
    <param name="max_frequency">3</param>
    <param name="buffer_size">30</param>
    <param name="distinct_snapshot_length">10</param>
    <param name="allowed_users">user123,user456</param>
     -->
     <!-- Optional (specific for adapters that inherit from
             com.lightstreamer.adapters.metadata.LiteralBasedProvider).
             Define how the modeMayBeAllowed method should behave, by
             associating to each item the modes in which it can be managed
             by the Server.
             Each triple of parameters of the form "item_family_<n>",
             "data_adapter_for_item_family_<n> (optional), and
             "modes_for_item_family_<n>" define respectively the item name
             pattern (in java.util.regex.Pattern format),
             the related Data Adapter, and the allowed
             modes (in comma separated format) for a family of items.
             Each item is assigned to the first family that matches its name
             and (if supplied) the related Data Adapter.
             If no families are specified at all, then modeMayBeAllowed
             always returns true, though this is not recommended, because
             the Server does not support more than one mode out of MERGE,
             DISTINCT, and COMMAND for the same item. In such a case, the
             Server would just manage each item in the mode specified by the
             first Client request it receives for the item and would be up to
             the Clients to ensure that the same item cannot be requested in
             two conflicting Modes.
             See LiteralBasedProvider javadoc. -->
    <param name="item_family_1">item.*</param>
    <param name="data_adapter_for_item_family_1">MyDataAdapter</param>
    <param name="modes_for_item_family_1">MERGE</param>
    <!--
    <param name="item_family_2">item.*</param>
    <param name="modes_for_item_family_2">MERGE,RAW</param>
     -->
  </metadata_provider>
```

Above, are shown only the specific parameters of *LiteralBasedProvider* Metadata Adapter. Use the generic template (see the [Java In-Process Adapter Interface Project](https://github.com/Lightstreamer/Lightstreamer-lib-adapter-java-inprocess#configuration) ) as a reference for a complete overview of configuration options.

## Build

To build your own version of the Java In-process Adapter library, you have two options:
either use [Maven](https://maven.apache.org/) (or other build tools) to take care of dependencies and building (recommended) or gather the necessary jars yourself and build it manually.
For the sake of simplicity only the Maven case is detailed here.

### Maven
You can easily build this library using Maven through the pom.xml file located in the root folder of this project. As an alternative, you can use an alternative build tool (e.g. Gradle, Ivy, etc.) by converting the provided pom.xml file.

Assuming Maven is installed and available in your path you can build the library by running

```sh
 mvn package
```

## External Links

- [Maven repository](https://mvnrepository.com/artifact/com.lightstreamer/ls-adapter-inprocess)

- [Examples](https://demos.lightstreamer.com/?p=lightstreamer&t=adapter&a=javaadapter)

- [API Reference](https://lightstreamer.com/sdks/ls-adapter-inprocess/8.1.0/api/index.html)

## Other GitHub projects using this library

- [Lightstreamer - Reusable Metadata Adapters - Java Adapter](https://github.com/Lightstreamer/Lightstreamer-example-ReusableMetadata-adapter-java)

## Support

For questions and support please use the [Official Forum](https://forum.lightstreamer.com/). The issue list of this page is **exclusively** for bug reports and feature requests.

## License

[Apache 2.0](https://opensource.org/licenses/Apache-2.0)

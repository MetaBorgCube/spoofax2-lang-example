#!/bin/sh

METABORG_VERSION="2.5.16"

# Download Stratego 2 artifact
mvn dependency:copy -Dartifact=org.metaborg:stratego.lang:$METABORG_VERSION:spoofax-language -DoutputDirectory=.

# Unpack
unzip stratego.lang-$METABORG_VERSION.spoofax-language target/metaborg/stratego.jar target/metaborg/sdf.tbl -d stratego.lang

# Move parse table into resources
mv stratego.lang/target/metaborg/sdf.tbl src/main/resources/stratego.tbl

# Install compiled Stratego code into local repo
rm -r repo
mvn org.apache.maven.plugins:maven-install-plugin:2.3.1:install-file -Dfile=stratego.lang/target/metaborg/stratego.jar -DgroupId=stratego.lang -DartifactId=stratego.lang.trans -Dversion=0.1.0-SNAPSHOT -Dpackaging=jar -DlocalRepositoryPath="$(pwd)/repo/"

# Clean up unzip dir and Stratego 2 artifact
rm -r stratego.lang
rm stratego.lang-$METABORG_VERSION.spoofax-language

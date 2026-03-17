# Using the parser from a Spoofax project in Java

Use `./download-stratego2.sh` in this directory to copy the parse table file and Stratego code from the Stratego 2 project.

Then build with Maven, and run `java -jar target/parse-0.1.0.jar ../../front/front.example/test.fro` to see the parser parse and output an abstract syntax tree to STDOUT.

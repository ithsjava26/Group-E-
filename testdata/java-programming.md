# Programming in Java

Java is a general purpose programming language that was released in 1995. It is used for web servers, Android apps, banking systems and many other kinds of software. Its slogan, "write once, run anywhere", describes its main idea: the same program should work on any computer that has Java installed.

## How Java programs run

A programmer writes source code in files that end with the extension .java. The compiler translates this code into bytecode, which is stored in .class files. The bytecode is not tied to one type of processor. Instead it is executed by the Java Virtual Machine, usually called the JVM, which exists for Windows, Linux and macOS. The JVM also contains a garbage collector that frees memory automatically when objects are no longer used, so the developer does not have to release it by hand.

## Objects and classes

Java is an object oriented language. A class describes what an object knows and what it can do. Fields store data, and methods contain the behaviour. An interface defines a set of methods that different classes can promise to provide, which lets code work with many types in the same way. Inheritance lets one class extend another, and encapsulation hides internal details behind public methods.

## Types and collections

Every variable in Java has a type, such as int for whole numbers, double for decimals, boolean for true or false and String for text. The compiler checks the types before the program starts, which catches many mistakes early. For groups of values the standard library offers collections, for example a List that keeps items in order, a Set that stores each value only once and a Map that connects keys to values.

## Handling errors

When something goes wrong at runtime, Java throws an exception. A program can catch it with a try and catch block and respond in a sensible way, for example by showing a clear error message instead of crashing. Resources such as files and database connections should be closed with try-with-resources.

## Tools and testing

Most projects use a build tool such as Maven or Gradle to download libraries and run the build. Unit tests written with JUnit check that each small piece of code works as intended, and they run automatically before the code is merged. Modern versions of Java also add records, which give short and readable classes for plain data.

# JSRM Java Solid Rocket Motor performance
This library can predict performance of solid rocket motor with any solid propellant and many different grain configuration.
JSRM is based on Richard Nakka SRM Excel file. 

### Grain configurations
- C slot
- End burner
- Finocyl
- Hollow cylinder
- Moon burner
- Rod and tube
- Star
- **your own grain** (by implementing com.github.jbgust.jsrm.application.motor.grain.GrainConfigutation)

### Propellants
- **KNDX** Potassium Nitrate/Dextrose, 65/35 O/F ratio
- **KNER coarse** = potassium nitrate/erythritol 65/35 O/F ratio, oxidizer granular or lightly milled prills
- **KNMN coarse** = potassium nitrate/mannitol 65/35 O/F ratio, oxidizer granular or lightly milled prills
- **KNSB coarse** potassium nitrate/sorbitol 65/35 O/F ratio, oxidizer granular or lightly milled prills
- **KNSB fine** potassium nitrate/sorbitol 65/35 O/F ratio, oxidizer finely milled
- **KNSU** potassium nitrate/sucrose 65/35 O/F ratio, oxidizer finely milled
- **KNXY** potassium nitrate/xylitol 65/35 O/F ratio
- **KNFR** potassium nitrate/fructose 65/35 O/F ratio
- **KNPSB** potassium nitrate/potassium perchlorate/sorbitol 35/30/35 O/O/F ratio

Or **your own propellant** by implementing com.github.jbgust.jsrm.application.motor.propellant.SolidPropellant

### Build status 
[![CircleCI](https://circleci.com/gh/jbgust/jsrm/tree/master.svg?style=svg)](https://circleci.com/gh/jbgust/jsrm/tree/master) [![Coverage Status](https://coveralls.io/repos/github/jbgust/jsrm/badge.svg?branch=master)](https://coveralls.io/github/jbgust/jsrm?branch=master)

# Usage
### Examples
See examples in tests [com.github.jbgust.jsrm.application.JSRMSimulationTest](https://github.com/jbgust/jsrm/blob/master/src/test/java/com/github/jbgust/jsrm/application/JSRMSimulationTest.java)

Simulations are thread safe: several `JSRMSimulation` can run at the same time, with built-in or custom propellants.

### Maven config
Easy integration to your source code with [Maven repository](https://search.maven.org/artifact/com.github.jbgust/Java-Solid-Rocket-Motor)

#### Java 25
```
<dependency>
  <groupId>com.github.jbgust</groupId>
  <artifactId>Java-Solid-Rocket-Motor</artifactId>
  <version>4.0</version>
</dependency>
```

#### Java 17
```
<dependency>
  <groupId>com.github.jbgust</groupId>
  <artifactId>Java-Solid-Rocket-Motor</artifactId>
  <version>3.3</version>
</dependency>
```

### What's new in 4.0
- Java 25 is required (use version 3.3 with Java 17)
- Star grain (and other shape grains): up to 16 times faster and much less memory
- Thread safe simulations: concurrent runs no longer share formulas or custom propellants

### Build
JDK 25 is required to build the library:
```
mvn clean install
```

### Javadoc
[https://jbgust.github.io/jsrm/](https://jbgust.github.io/jsrm/)

### Licence
* [MotorSim - Bill Kuker](https://github.com/bkuker/motorsim)
* [SRM - Richard Nakka](http://nakka-rocketry.net/softw.html#SRM)

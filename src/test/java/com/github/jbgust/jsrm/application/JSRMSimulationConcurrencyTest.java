package com.github.jbgust.jsrm.application;

import static com.github.jbgust.jsrm.application.motor.grain.GrainSurface.EXPOSED;
import static com.github.jbgust.jsrm.application.motor.grain.GrainSurface.INHIBITED;
import static com.github.jbgust.jsrm.application.motor.propellant.PropellantType.KNDX;
import static com.github.jbgust.jsrm.application.motor.propellant.PropellantType.KNSB_FINE;
import static com.github.jbgust.jsrm.application.motor.propellant.PropellantType.KNSU;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.github.jbgust.jsrm.application.motor.CombustionChamber;
import com.github.jbgust.jsrm.application.motor.PropellantGrain;
import com.github.jbgust.jsrm.application.motor.SolidRocketMotor;
import com.github.jbgust.jsrm.application.motor.grain.HollowCylinderGrain;
import com.github.jbgust.jsrm.application.motor.propellant.SolidPropellant;
import com.github.jbgust.jsrm.application.result.JSRMResult;
import com.github.jbgust.jsrm.utils.KNDX_SRM_2014;
import com.github.jbgust.jsrm.utils.KNSU_SRM_2014;

/**
 * JSRM is used by a web server (METEOR) where simulations run at the same time:
 * concurrent simulations must not interfere with each other.
 */
class JSRMSimulationConcurrencyTest {

    private static final int THREADS = 8;
    private static final int RUNS_BY_MOTOR = 6;

    @Test
    void concurrentSimulationsShouldGiveTheSameResultsAsSequentialSimulations() throws Exception {
        List<Supplier<SolidRocketMotor>> motors = List.of(
                () -> motor(KNSU, 30, 10, 70, 10),
                () -> motor(KNDX, 40, 15, 100, 12),
                () -> motor(KNSB_FINE, 21.2, 8, 60, 6),
                // custom propellants (not registered) are registered by each simulation
                () -> motor(new KNSU_SRM_2014(), 30, 10, 70, 10),
                () -> motor(new KNDX_SRM_2014(), 40, 15, 100, 12));

        List<String> expectedResults = new ArrayList<>();
        for (Supplier<SolidRocketMotor> motor : motors) {
            expectedResults.add(run(motor.get()));
        }

        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<String>> results = new ArrayList<>();
            List<String> expected = new ArrayList<>();
            for (int i = 0; i < RUNS_BY_MOTOR; i++) {
                for (int m = 0; m < motors.size(); m++) {
                    Supplier<SolidRocketMotor> motor = motors.get(m);
                    expected.add(expectedResults.get(m));
                    results.add(executor.submit((Callable<String>) () -> {
                        start.await();
                        return run(motor.get());
                    }));
                }
            }
            start.countDown();

            for (int i = 0; i < results.size(); i++) {
                assertThat(results.get(i).get(2, TimeUnit.MINUTES))
                        .as("simulation %d", i)
                        .isEqualTo(expected.get(i));
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private static SolidRocketMotor motor(SolidPropellant propellant, double outerDiameter, double coreDiameter, double length, double throatDiameter) {
        return new SolidRocketMotor(
                new PropellantGrain(propellant, new HollowCylinderGrain(outerDiameter, coreDiameter, length, 1, INHIBITED, EXPOSED, EXPOSED)),
                new CombustionChamber(outerDiameter + 5, length + 10), throatDiameter);
    }

    private static String run(SolidRocketMotor motor) {
        try {
            JSRMResult result = new JSRMSimulation(motor).run(new JSRMConfigBuilder().withSafeKNFailure(true).createJSRMConfig());
            return result.getTotalImpulseInNewtonSecond() + "|" + result.getMaxChamberPressureInMPa() + "|"
                    + result.getThrustTimeInSecond() + "|" + result.getSpecificImpulseInSecond();
        } catch (Exception e) {
            return "FAILED: " + e + (e.getCause() != null ? " / " + e.getCause() : "");
        }
    }
}

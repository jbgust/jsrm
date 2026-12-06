package com.github.jbgust.jsrm.application;

import com.github.jbgust.jsrm.application.motor.propellant.SolidPropellant;
import com.github.jbgust.jsrm.application.exception.UnregisteredPropellantException;
import com.github.jbgust.jsrm.application.motor.propellant.PropellantType;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * Propellants used by the simulations are identified by an ID (the formulas only handle numbers).
 * This registry is shared by all the simulations, which can run at the same time (e.g. on a web server),
 * so it must be thread safe and must not keep the propellants used only by one simulation.
 */
public class RegisteredPropellant {

    /**
     * Native propellants and propellants registered with {@link #registerPropellant(SolidPropellant)}
     */
    private static final Map<Integer, SolidPropellant> registeredPropellant = new ConcurrentHashMap<>();

    /**
     * Propellants registered only for the time of a simulation, see {@link #registerForSimulation(SolidPropellant)}
     */
    private static final Map<Integer, SolidPropellant> simulationPropellant = new ConcurrentHashMap<>();

    private static final AtomicInteger lastId;

    static {
        Stream.of(PropellantType.values()).forEach(propellant -> registeredPropellant.put(propellant.getId(), propellant));
        lastId = new AtomicInteger(Stream.of(PropellantType.values()).mapToInt(PropellantType::getId).max().orElse(0));
    }

    /**
     * Use to register custom propellant, if the propellant is already registered the function return it's ID
     * @param solidPropellant the propellant you want to register for usage in calculation
     * @return the id of the propellant (used by RegisteredPropellant.getSolidPropellant())
     */
    public static synchronized Integer registerPropellant(SolidPropellant solidPropellant){
        return findPropellant(solidPropellant)
                .orElseGet(() -> register(registeredPropellant, solidPropellant));
    }

    /**
     * Register the propellant for a single simulation: native propellants and propellants registered with
     * {@link #registerPropellant(SolidPropellant)} keep their ID, the others get a new ID that must be released
     * at the end of the simulation with {@link #releaseSimulationPropellant(int)}.
     * Each simulation gets its own ID, so concurrent simulations never share (nor release) the same one.
     * @param solidPropellant the propellant used by the simulation
     * @return the id of the propellant (used by RegisteredPropellant.getSolidPropellant())
     */
    static Integer registerForSimulation(SolidPropellant solidPropellant) {
        return findPropellant(solidPropellant)
                .orElseGet(() -> register(simulationPropellant, solidPropellant));
    }

    /**
     * Release a propellant registered with {@link #registerForSimulation(SolidPropellant)}.
     * Native propellants and propellants registered with {@link #registerPropellant(SolidPropellant)} are kept.
     * @param propellantId the id of the propellant
     */
    static void releaseSimulationPropellant(int propellantId) {
        simulationPropellant.remove(propellantId);
    }

    private static Integer register(Map<Integer, SolidPropellant> propellants, SolidPropellant solidPropellant) {
        Integer nextId = lastId.incrementAndGet();
        propellants.put(nextId, solidPropellant);
        return nextId;
    }

    private static Optional<Integer> findPropellant(SolidPropellant solidPropellant) {
        if (solidPropellant instanceof PropellantType) {
            return Optional.of(((PropellantType) solidPropellant).getId());
        }

        return registeredPropellant.entrySet().stream()
                .filter(entry -> solidPropellant.equals(entry.getValue()))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    /**
     * Return the propellant
     * @param propellantId the id of the propellant
     * @return the propellant
     * @throws UnregisteredPropellantException if the propellant is not registered
     */
    public static SolidPropellant getSolidPropellant(int propellantId) {
        SolidPropellant propellant = registeredPropellant.get(propellantId);

        if(propellant == null){
            propellant = simulationPropellant.get(propellantId);
        }

        if(propellant == null){
            throw new UnregisteredPropellantException(propellantId);
        }

        return propellant;
    }
}

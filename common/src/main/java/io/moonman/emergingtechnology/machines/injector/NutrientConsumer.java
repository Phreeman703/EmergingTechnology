package io.moonman.emergingtechnology.machines.injector;

// A block entity that accepts nutrient fluid pushed by an adjacent Injector
// (grow beds, injector chaining).
public interface NutrientConsumer {
    // Fills up to amountMb of nutrient; returns the accepted amount in mB.
    int fillNutrient(int amountMb);
}

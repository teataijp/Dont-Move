package com.dontmove.task;

import com.dontmove.core.Room;

import java.util.Random;

final class Jobs {
    private Jobs() {}
    static Job create(TaskManager m, int number, Random r, Room cleaning) {
        return switch (number) {
            case 1 -> new JobsA.Chemistry(m, r);
            case 2 -> new JobsA.ReactorJob(m, r);
            case 3 -> new JobsA.PowerJob(m, r);
            case 4 -> new JobsA.Kitchen(m, r);
            case 5 -> new JobsA.CargoJob(m, r);
            case 6 -> new JobsA.Biology(m, r);
            case 7 -> new JobsA.Greenhouse(m, r);
            case 8 -> new JobsA.CommsJob(m, r);
            case 9 -> new JobsB.WasteJob(m, r);
            case 10 -> new JobsB.Orbits(m, r);
            case 11 -> new JobsB.Batteries(m, r);
            case 12 -> new JobsB.PressureJob(m, r);
            case 13 -> new JobsB.Assembly(m, r);
            case 14 -> new JobsB.Cleaning(m, r, cleaning);
            case 15 -> new JobsB.Aquarium(m, r);
            case 16 -> new JobsB.Calibration(m, r);
            default -> throw new IllegalArgumentException("job " + number);
        };
    }
}

package com.backroomsmod;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;

public final class ModSounds {
    public static final SoundEvent LEVEL0_HUM = register("ambient.level0.hum");
    public static final SoundEvent LEVEL0_MOOD = register("ambient.level0.mood");
    public static final SoundEvent LEVEL1_LOOP = register("ambient.level1.loop");
    public static final SoundEvent LEVEL2_LOOP = register("ambient.level2.loop");
    public static final SoundEvent POOLROOMS_LOOP = register("ambient.poolrooms.loop");
    public static final SoundEvent RUN_LOOP = register("ambient.run.loop");
    public static final SoundEvent MALL_LOOP = register("ambient.mall.loop");
    public static final SoundEvent SCHOOL_LOOP = register("ambient.school.loop");
    public static final SoundEvent END_LOOP = register("ambient.the_threshold.loop");
    public static final SoundEvent OFFICE_LOOP = register("ambient.office.loop");
    public static final SoundEvent FACILITY_LOOP = register("ambient.facility.loop");
    public static final SoundEvent DRAINED_LOOP = register("ambient.drained.loop");
    public static final SoundEvent SUBWAY_LOOP = register("ambient.subway.loop");
    public static final SoundEvent GREENHOUSE_LOOP = register("ambient.greenhouse.loop");
    public static final SoundEvent LIGHT_FLICKER = register("block.fluorescent_light.flicker");
    public static final SoundEvent NOCLIP = register("event.noclip");
    public static final SoundEvent STALKER_ATTACK = register("entity.stalker.attack");
    public static final SoundEvent WHISPER = register("ambient.hallucination.whisper");
    public static final SoundEvent HEARTBEAT = register("ambient.hallucination.heartbeat");
    public static final SoundEvent PARKING_LOOP = register("ambient.parking.loop");
    public static final SoundEvent HOTEL_LOOP = register("ambient.hotel.loop");
    public static final SoundEvent JUMPSCARE = register("entity.jumpscare");
    public static final SoundEvent VANISH = register("entity.vanish");
    public static final SoundEvent HOUND_GROWL = register("entity.hound.growl");
    public static final SoundEvent GIGGLE = register("entity.party_guest.giggle");
    public static final SoundEvent NIGHTMARE_ARRIVE = register("entity.nightmare.arrive");
    public static final SoundEvent PAGER = register("item.pager.beep");
    public static final SoundEvent TAPE = register("item.vhs_tape.play");

    private static SoundEvent register(String name) {
        var id = BackroomsMod.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {}
}

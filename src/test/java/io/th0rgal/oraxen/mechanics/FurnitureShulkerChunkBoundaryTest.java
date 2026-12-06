package io.th0rgal.oraxen.mechanics;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Shulker;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class FurnitureShulkerChunkBoundaryTest extends MechanicTestSupport {

    @Test
    void hitboxesForOneFurnitureCanResolveIntoDifferentChunks() throws Exception {
        World world = mock(World.class);
        Location root = new Location(world, 15, 64, 0);

        Location first = hitboxLocation(root, 0.0, 0.0, 0.0);
        Location second = hitboxLocation(root, 1.0, 0.0, 0.0);
        Location third = hitboxLocation(root, -16.0, 0.0, 0.0);

        assertEquals(0, first.getBlockX() >> 4);
        assertEquals(1, second.getBlockX() >> 4);
        assertEquals(-1, third.getBlockX() >> 4);
        assertEquals(world, first.getWorld());
        assertEquals(world, second.getWorld());
        assertEquals(world, third.getWorld());
    }

    @Test
    void multipleHitboxesInOneVehiclePreventAccidentalVehicleRemovalOnChunkLoad() throws Exception {
        ItemDisplay vehicle = mock(ItemDisplay.class);
        Shulker firstHitbox = hitbox();
        Shulker secondHitbox = hitbox();
        when(vehicle.getPassengers()).thenReturn(List.of(firstHitbox, secondHitbox));

        EntitiesLoadEvent event = mock(EntitiesLoadEvent.class);
        when(event.getEntities()).thenReturn(List.of(vehicle));

        Object listener = newListener();
        invoke(listener, "onEntitiesLoad", EntitiesLoadEvent.class, event);

        verify(vehicle, never()).remove();
    }

    private static Shulker hitbox() {
        Shulker shulker = mock(Shulker.class);
        var data = mock(org.bukkit.persistence.PersistentDataContainer.class);
        when(shulker.getPersistentDataContainer()).thenReturn(data);
        when(data.has(any())).thenReturn(true);
        return shulker;
    }

    private static Class<?> listenerType() throws ClassNotFoundException {
        return Class.forName(
                "io.th0rgal.oraxen.mechanics.provided.gameplay.furniture.FurnitureShulkerEntities");
    }

    private static Location hitboxLocation(Location root, double x, double y, double z) throws Exception {
        Method method = listenerType().getDeclaredMethod(
                "hitboxLocation", Location.class, org.bukkit.util.Vector.class, float.class);
        method.setAccessible(true);
        return (Location) method.invoke(null, root, new org.bukkit.util.Vector(x, y, z), 0.0f);
    }

    private static Object newListener() throws Exception {
        var constructor = listenerType().getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static void invoke(Object listener, String name, Class<?> parameter, Object event) throws Exception {
        Method method = listener.getClass().getDeclaredMethod(name, parameter);
        method.setAccessible(true);
        method.invoke(listener, event);
    }
}

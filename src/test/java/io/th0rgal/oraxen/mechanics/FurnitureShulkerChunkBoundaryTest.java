package io.th0rgal.oraxen.mechanics;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Shulker;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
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
        Class<?> listenerClass = listenerType();
        NamespacedKey vehicleKey = staticKey(listenerClass, "SHULKER_VEHICLE_KEY");
        NamespacedKey hitboxKey = staticKey(listenerClass, "SHULKER_OFFSET_KEY");

        ItemDisplay vehicle = mock(ItemDisplay.class);
        PersistentDataContainer vehicleData = mock(PersistentDataContainer.class);
        when(vehicle.getPersistentDataContainer()).thenReturn(vehicleData);
        when(vehicleData.has(vehicleKey)).thenReturn(true);

        Shulker firstHitbox = hitbox(hitboxKey);
        Shulker secondHitbox = hitbox(hitboxKey);
        when(vehicle.getPassengers()).thenReturn(List.of(firstHitbox, secondHitbox));

        EntitiesLoadEvent event = mock(EntitiesLoadEvent.class);
        when(event.getEntities()).thenReturn(List.of(vehicle));

        Object listener = newListener(listenerClass);
        invoke(listener, "onEntitiesLoad", EntitiesLoadEvent.class, event);

        verify(vehicle, never()).remove();
    }

    private static Shulker hitbox(NamespacedKey hitboxKey) {
        Shulker shulker = mock(Shulker.class);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(shulker.getPersistentDataContainer()).thenReturn(data);
        when(data.has(hitboxKey)).thenReturn(true);
        return shulker;
    }

    private static Class<?> listenerType() throws ClassNotFoundException {
        return Class.forName(
                "io.th0rgal.oraxen.mechanics.provided.gameplay.furniture.FurnitureShulkerEntities");
    }

    private static NamespacedKey staticKey(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return (NamespacedKey) field.get(null);
    }

    private static Location hitboxLocation(Location root, double x, double y, double z) throws Exception {
        Method method = listenerType().getDeclaredMethod(
                "hitboxLocation", Location.class, org.bukkit.util.Vector.class, float.class);
        method.setAccessible(true);
        return (Location) method.invoke(null, root, new org.bukkit.util.Vector(x, y, z), 0.0f);
    }

    private static Object newListener(Class<?> type) throws Exception {
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static void invoke(Object listener, String name, Class<?> parameter, Object event) throws Exception {
        Method method = listener.getClass().getDeclaredMethod(name, parameter);
        method.setAccessible(true);
        method.invoke(listener, event);
    }
}

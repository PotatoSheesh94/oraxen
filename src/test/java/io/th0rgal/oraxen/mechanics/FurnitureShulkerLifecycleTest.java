package io.th0rgal.oraxen.mechanics;

import io.th0rgal.oraxen.api.events.OraxenItemsLoadedEvent;
import io.th0rgal.oraxen.nms.NMSHandler;
import io.th0rgal.oraxen.nms.NMSHandlers;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Shulker;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FurnitureShulkerLifecycleTest extends MechanicTestSupport {

    @Test
    void removesOrphanedVehicleWhenItsChunkLoadsWithoutAHitboxPassenger() throws Exception {
        Object listener = newListener();
        ItemDisplay vehicle = mock(ItemDisplay.class);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(vehicle.getPersistentDataContainer()).thenReturn(data);
        when(data.has(any())).thenReturn(true);
        when(vehicle.getPassengers()).thenReturn(List.of());

        EntitiesLoadEvent event = mock(EntitiesLoadEvent.class);
        when(event.getEntities()).thenReturn(List.of(vehicle));

        invoke(listener, "onEntitiesLoad", EntitiesLoadEvent.class, event);

        verify(vehicle).remove();
    }

    @Test
    void unloadsShulkerHitboxFromNmsTrackingWithoutRemovingItsPersistentEntity() throws Exception {
        Object listener = newListener();
        Shulker shulker = mock(Shulker.class);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(shulker.getPersistentDataContainer()).thenReturn(data);
        when(data.has(any())).thenReturn(true);

        EntityRemoveEvent event = mock(EntityRemoveEvent.class);
        when(event.getEntity()).thenReturn(shulker);
        when(event.getCause()).thenReturn(EntityRemoveEvent.Cause.UNLOAD);

        NMSHandler handler = mock(NMSHandler.class);
        try (var handlers = mockStatic(NMSHandlers.class)) {
            handlers.when(NMSHandlers::getHandler).thenReturn(handler);

            invoke(listener, "onEntityRemove", EntityRemoveEvent.class, event);

            verify(handler).untrackFurnitureHitbox(shulker);
            verify(shulker, never()).remove();
            verify(data, never()).remove(any());
        }
    }

    private static Object newListener() throws Exception {
        Class<?> type = Class.forName(
                "io.th0rgal.oraxen.mechanics.provided.gameplay.furniture.FurnitureShulkerEntities");
        Constructor<?> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static void invoke(Object listener, String name, Class<?> parameter, Object event) throws Exception {
        Method method = listener.getClass().getDeclaredMethod(name, parameter);
        method.setAccessible(true);
        method.invoke(listener, event);
    }
}

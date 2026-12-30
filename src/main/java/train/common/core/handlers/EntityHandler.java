/*******************************************************************************
 * Copyright (c) 2012 Mrbrutal. All rights reserved.
 * 
 * @name TrainCraft
 * @author Mrbrutal
 ******************************************************************************/

package train.common.core.handlers;

import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import train.common.Traincraft;
import train.common.api.EntityBogie;
import train.common.core.EntityIds;
import train.common.entity.zeppelin.EntityZeppelinOneBalloon;
import train.common.entity.zeppelin.EntityZeppelinTwoBalloons;
import train.common.library.EnumTrains;
import train.common.library.Info;

public class EntityHandler {
	public static void init() {
		EntityRegistry.registerModEntity(new ResourceLocation(Info.modID, "zeppelin"), EntityZeppelinTwoBalloons.class, "zeppelin", EntityIds.ZEPPELIN, Traincraft.instance, 512, 3, true);//zepplin
		EntityRegistry.registerModEntity(new ResourceLocation(Info.modID, "entity_front_bogie"), EntityBogie.class, "Entity Front Bogie", EntityIds.LOCOMOTIVE_BOGIE, Traincraft.instance, 800, ConfigHandler.UPDATE_FREQUENCY, true);//front bogie
		EntityRegistry.registerModEntity(new ResourceLocation(Info.modID, "zeppelin_big"), EntityZeppelinOneBalloon.class, "zeppelin big", EntityIds.ZEPPELIN_BIG, Traincraft.instance, 512, 3, true);//zepplin big
		int trainID= 32;
		java.util.Set<String> ids = new java.util.HashSet<>();
		for(EnumTrains trains : EnumTrains.values()){
			// two heavyweight cars differ only in a capital letter: under one id the baggage car could not be saved, it was gone after a reload
			String id = trains.name().toLowerCase(java.util.Locale.ROOT);
			if (trains == EnumTrains.freightHeavyweight) id += "_baggage";
			if (!ids.add(id)) throw new IllegalStateException("two trains with the id " + id);
			EntityRegistry.registerModEntity(new ResourceLocation(Info.modID, id), trains.getEntityClass(), trains.getInternalName(), trainID, Traincraft.instance, 800, ConfigHandler.UPDATE_FREQUENCY, true);
			trainID++;
			if(trainID== 112 || trainID==51){
				trainID++;
			}
		}
	}

	public static Entity getEntityServer(World world, int entityId) {
		if ((world != null) && (world instanceof WorldServer)) {
			return ((WorldServer) world).getEntityByID(entityId);
		}
		return null;
	}
}
package io.github.pseudoquark.item;

import com.google.gson.JsonObject;
import io.github.pseudoquark.Content;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public class PqBlockItem extends BlockItem {
	private final @Nullable JsonObject derived;

	public PqBlockItem(Block block, Properties properties, @Nullable JsonObject derived) {
		super(block, properties);
		this.derived = derived;
	}

	@Override
	public Component getName(ItemStack stack) {
		return derived != null ? Content.derivedName(derived) : super.getName(stack);
	}
}

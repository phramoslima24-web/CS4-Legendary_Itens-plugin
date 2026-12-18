        // Esconde todas as peças de armadura, incluindo capacete e élitros.
        viewer.sendEquipmentChange(target, EquipmentSlot.HEAD, AIR);
        viewer.sendEquipmentChange(target, EquipmentSlot.CHEST, AIR);
        viewer.sendEquipmentChange(target, EquipmentSlot.LEGS, AIR);
        viewer.sendEquipmentChange(target, EquipmentSlot.FEET, AIR);
    }

    private void restoreEquipment(Player viewer, Player target) {

        var equipment = target.getInventory();

        ItemStack mainHand = equipment.getItemInMainHand();
        ItemStack offHand = equipment.getItemInOffHand();
        ItemStack helmet = equipment.getHelmet();
        ItemStack chestplate = equipment.getChestplate();
        ItemStack leggings = equipment.getLeggings();
        ItemStack boots = equipment.getBoots();

        viewer.sendEquipmentChange(target, EquipmentSlot.HAND,
            mainHand == null ? AIR : mainHand);
        viewer.sendEquipmentChange(target, EquipmentSlot.OFF_HAND,
            offHand == null ? AIR : offHand);
        viewer.sendEquipmentChange(target, EquipmentSlot.HEAD,
            helmet == null ? AIR : helmet);
        viewer.sendEquipmentChange(target, EquipmentSlot.CHEST,
            chestplate == null ? AIR : chestplate);
        viewer.sendEquipmentChange(target, EquipmentSlot.LEGS,
            leggings == null ? AIR : leggings);
        viewer.sendEquipmentChange(target, EquipmentSlot.FEET,
            boots == null ? AIR : boots);
    }

}

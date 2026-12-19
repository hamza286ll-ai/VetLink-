ALTER TABLE `animals` ADD CONSTRAINT `animals_id_ownerUserId_unique` UNIQUE(`id`,`ownerUserId`);
--> statement-breakpoint
ALTER TABLE `health_records` ADD CONSTRAINT `health_records_animal_owner_fk` FOREIGN KEY (`animalId`,`ownerUserId`) REFERENCES `animals`(`id`,`ownerUserId`) ON DELETE cascade ON UPDATE no action;

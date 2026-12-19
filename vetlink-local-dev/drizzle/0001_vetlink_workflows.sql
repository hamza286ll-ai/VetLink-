CREATE TABLE `account_profiles` (
	`id` int AUTO_INCREMENT NOT NULL,
	`userId` int NOT NULL,
	`accountType` enum('owner','provider') NOT NULL,
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	`updatedAt` timestamp NOT NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP,
	CONSTRAINT `account_profiles_id` PRIMARY KEY(`id`),
	CONSTRAINT `account_profiles_userId_unique` UNIQUE(`userId`)
);
--> statement-breakpoint
CREATE TABLE `animals` (
	`id` int AUTO_INCREMENT NOT NULL,
	`ownerUserId` int NOT NULL,
	`name` varchar(120) NOT NULL,
	`species` varchar(80) NOT NULL,
	`breed` varchar(120),
	`animalType` enum('pet','livestock') NOT NULL,
	`sex` enum('female','male','unknown') NOT NULL DEFAULT 'unknown',
	`birthDate` date,
	`notes` text,
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	`updatedAt` timestamp NOT NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP,
	CONSTRAINT `animals_id` PRIMARY KEY(`id`)
);
--> statement-breakpoint
CREATE TABLE `health_records` (
	`id` int AUTO_INCREMENT NOT NULL,
	`animalId` int NOT NULL,
	`ownerUserId` int NOT NULL,
	`recordType` enum('vaccination','treatment','visit') NOT NULL,
	`title` varchar(180) NOT NULL,
	`recordedAt` date NOT NULL,
	`notes` text,
	`professionalName` varchar(160),
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	CONSTRAINT `health_records_id` PRIMARY KEY(`id`)
);
--> statement-breakpoint
CREATE TABLE `provider_profiles` (
	`id` int AUTO_INCREMENT NOT NULL,
	`userId` int NOT NULL,
	`displayName` varchar(160) NOT NULL,
	`serviceCategory` enum('doctors','pharmacies','labs','clinics','home-visits','livestock') NOT NULL,
	`animalScope` enum('pets','livestock','both') NOT NULL,
	`location` varchar(120) NOT NULL,
	`address` varchar(255),
	`contactPhone` varchar(40) NOT NULL,
	`contactEmail` varchar(320),
	`description` text,
	`workingHours` json,
	`verificationStatus` enum('pending','verified','rejected') NOT NULL DEFAULT 'pending',
	`reviewedBy` int,
	`reviewNote` varchar(500),
	`reviewedAt` datetime,
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	`updatedAt` timestamp NOT NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP,
	CONSTRAINT `provider_profiles_id` PRIMARY KEY(`id`),
	CONSTRAINT `provider_profiles_userId_unique` UNIQUE(`userId`)
);
--> statement-breakpoint
CREATE TABLE `service_requests` (
	`id` int AUTO_INCREMENT NOT NULL,
	`ownerUserId` int NOT NULL,
	`providerId` int,
	`animalId` int,
	`serviceCategory` enum('doctors','pharmacies','labs','clinics','home-visits','livestock') NOT NULL,
	`location` varchar(120) NOT NULL,
	`description` text NOT NULL,
	`preferredAt` datetime,
	`requestStatus` enum('requested','accepted','declined','completed','cancelled') NOT NULL DEFAULT 'requested',
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	`updatedAt` timestamp NOT NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP,
	CONSTRAINT `service_requests_id` PRIMARY KEY(`id`)
);
--> statement-breakpoint
ALTER TABLE `account_profiles` ADD CONSTRAINT `account_profiles_userId_users_id_fk` FOREIGN KEY (`userId`) REFERENCES `users`(`id`) ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `animals` ADD CONSTRAINT `animals_ownerUserId_users_id_fk` FOREIGN KEY (`ownerUserId`) REFERENCES `users`(`id`) ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `health_records` ADD CONSTRAINT `health_records_animalId_animals_id_fk` FOREIGN KEY (`animalId`) REFERENCES `animals`(`id`) ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `health_records` ADD CONSTRAINT `health_records_ownerUserId_users_id_fk` FOREIGN KEY (`ownerUserId`) REFERENCES `users`(`id`) ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `provider_profiles` ADD CONSTRAINT `provider_profiles_userId_users_id_fk` FOREIGN KEY (`userId`) REFERENCES `users`(`id`) ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `provider_profiles` ADD CONSTRAINT `provider_profiles_reviewedBy_users_id_fk` FOREIGN KEY (`reviewedBy`) REFERENCES `users`(`id`) ON DELETE set null ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `service_requests` ADD CONSTRAINT `service_requests_ownerUserId_users_id_fk` FOREIGN KEY (`ownerUserId`) REFERENCES `users`(`id`) ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `service_requests` ADD CONSTRAINT `service_requests_providerId_provider_profiles_id_fk` FOREIGN KEY (`providerId`) REFERENCES `provider_profiles`(`id`) ON DELETE set null ON UPDATE no action;
--> statement-breakpoint
ALTER TABLE `service_requests` ADD CONSTRAINT `service_requests_animalId_animals_id_fk` FOREIGN KEY (`animalId`) REFERENCES `animals`(`id`) ON DELETE set null ON UPDATE no action;

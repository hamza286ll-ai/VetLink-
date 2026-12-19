CREATE TABLE `rate_limit_counters` (
	`bucketKey` varchar(191) NOT NULL,
	`scope` varchar(32) NOT NULL,
	`hitCount` int NOT NULL DEFAULT 1,
	`windowStart` datetime NOT NULL,
	`expiresAt` datetime NOT NULL,
	`updatedAt` timestamp NOT NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP,
	CONSTRAINT `rate_limit_counters_bucketKey` PRIMARY KEY(`bucketKey`)
);
--> statement-breakpoint
CREATE INDEX `rate_limit_counters_expiresAt_idx` ON `rate_limit_counters` (`expiresAt`);

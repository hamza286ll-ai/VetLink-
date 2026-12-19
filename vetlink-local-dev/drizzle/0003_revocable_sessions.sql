CREATE TABLE `preview_session_exchanges` (
	`tokenHash` binary(32) NOT NULL,
	`consumedAt` timestamp NOT NULL DEFAULT (now()),
	`expiresAt` datetime NOT NULL,
	CONSTRAINT `preview_session_exchanges_tokenHash` PRIMARY KEY(`tokenHash`)
);
--> statement-breakpoint
CREATE TABLE `user_sessions` (
	`tokenHash` binary(32) NOT NULL,
	`userId` int NOT NULL,
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	`expiresAt` datetime NOT NULL,
	`revokedAt` datetime,
	CONSTRAINT `user_sessions_tokenHash` PRIMARY KEY(`tokenHash`)
);
--> statement-breakpoint
ALTER TABLE `user_sessions` ADD CONSTRAINT `user_sessions_userId_users_id_fk` FOREIGN KEY (`userId`) REFERENCES `users`(`id`) ON DELETE cascade ON UPDATE no action;
--> statement-breakpoint
CREATE INDEX `preview_session_exchanges_expiresAt_idx` ON `preview_session_exchanges` (`expiresAt`);
--> statement-breakpoint
CREATE INDEX `user_sessions_userId_idx` ON `user_sessions` (`userId`);
--> statement-breakpoint
CREATE INDEX `user_sessions_expiresAt_idx` ON `user_sessions` (`expiresAt`);

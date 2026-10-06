# R8 rules for FaceDown OSS.
#
# Nothing extra is needed today: the app uses no reflection-based serialisation (backups use
# the platform's org.json), and Room, DataStore and Compose ship their own consumer rules.
# Add keep rules here if a future change introduces reflection.

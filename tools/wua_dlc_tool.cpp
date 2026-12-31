// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

// Host utility for Fractal v0.4-beta: inspect .wua (ZArchive) partitions, extract Update (0005000e)
// and DLC (0005000c) partitions to Loadiine folders, and build base-only (00050000) .wua files for
// clean Before vs After DLC/Update installer proof.
#include <zarchive/zarchivereader.h>
#include <zarchive/zarchivewriter.h>

#include <cstdio>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <memory>
#include <string>
#include <vector>

namespace fs = std::filesystem;

static bool ExtractDir(ZArchiveReader* reader, ZArchiveNodeHandle dirNode, const std::string& vpath, const fs::path& outDir)
{
	std::error_code ec;
	fs::create_directories(outDir, ec);
	const uint32_t count = reader->GetDirEntryCount(dirNode);
	std::vector<uint8_t> buf(256 * 1024);
	for (uint32_t i = 0; i < count; ++i)
	{
		ZArchiveReader::DirEntry entry{};
		if (!reader->GetDirEntry(dirNode, i, entry))
			continue;
		std::string name(entry.name);
		std::string childVPath = vpath.empty() ? name : (vpath + "/" + name);
		ZArchiveNodeHandle childNode = reader->LookUp(childVPath, true, true);
		if (childNode == ZARCHIVE_INVALID_NODE)
			continue;
		if (entry.isDirectory)
		{
			if (!ExtractDir(reader, childNode, childVPath, outDir / name))
				return false;
		}
		else if (entry.isFile)
		{
			std::ofstream ofs(outDir / name, std::ios::binary | std::ios::trunc);
			if (!ofs)
				return false;
			const uint64_t fsize = reader->GetFileSize(childNode);
			uint64_t off = 0;
			while (off < fsize)
			{
				const uint64_t chunk = std::min<uint64_t>(buf.size(), fsize - off);
				const uint64_t got = reader->ReadFromFile(childNode, off, chunk, buf.data());
				if (got == 0)
					break;
				ofs.write(reinterpret_cast<const char*>(buf.data()), static_cast<std::streamsize>(got));
				off += got;
			}
		}
	}
	return true;
}

static bool CopyDirToWriter(ZArchiveReader* reader, ZArchiveWriter* writer, ZArchiveNodeHandle dirNode, const std::string& srcVPath, const std::string& dstVPath)
{
	writer->MakeDir(dstVPath.c_str(), true);
	const uint32_t count = reader->GetDirEntryCount(dirNode);
	std::vector<uint8_t> buf(256 * 1024);
	for (uint32_t i = 0; i < count; ++i)
	{
		ZArchiveReader::DirEntry entry{};
		if (!reader->GetDirEntry(dirNode, i, entry))
			continue;
		std::string name(entry.name);
		std::string childSrc = srcVPath + "/" + name;
		std::string childDst = dstVPath + "/" + name;
		ZArchiveNodeHandle childNode = reader->LookUp(childSrc, true, true);
		if (childNode == ZARCHIVE_INVALID_NODE)
			continue;
		if (entry.isDirectory)
		{
			if (!CopyDirToWriter(reader, writer, childNode, childSrc, childDst))
				return false;
		}
		else if (entry.isFile)
		{
			writer->StartNewFile(childDst.c_str());
			const uint64_t fsize = reader->GetFileSize(childNode);
			uint64_t off = 0;
			while (off < fsize)
			{
				const uint64_t chunk = std::min<uint64_t>(buf.size(), fsize - off);
				const uint64_t got = reader->ReadFromFile(childNode, off, chunk, buf.data());
				if (got == 0)
					break;
				writer->AppendData(buf.data(), static_cast<size_t>(got));
				off += got;
			}
		}
	}
	return true;
}

static int CmdList(const fs::path& wuaPath)
{
	std::unique_ptr<ZArchiveReader> reader(ZArchiveReader::OpenFromFile(wuaPath));
	if (!reader)
	{
		std::fprintf(stderr, "Failed to open %s\n", wuaPath.c_str());
		return 1;
	}
	ZArchiveNodeHandle root = reader->LookUp("", false, true);
	if (root == ZARCHIVE_INVALID_NODE)
		return 1;
	const uint32_t count = reader->GetDirEntryCount(root);
	for (uint32_t i = 0; i < count; ++i)
	{
		ZArchiveReader::DirEntry entry{};
		if (!reader->GetDirEntry(root, i, entry) || !entry.isDirectory)
			continue;
		std::string name(entry.name);
		const char* kind = "OTHER";
		if (name.rfind("00050000", 0) == 0) kind = "BASE";
		else if (name.rfind("0005000e", 0) == 0 || name.rfind("0005000E", 0) == 0) kind = "UPDATE";
		else if (name.rfind("0005000c", 0) == 0 || name.rfind("0005000C", 0) == 0) kind = "DLC";
		std::printf("%s\t%s\n", kind, name.c_str());
	}
	return 0;
}

static int CmdExtract(const fs::path& wuaPath, const std::string& partName, const fs::path& outDir)
{
	std::unique_ptr<ZArchiveReader> reader(ZArchiveReader::OpenFromFile(wuaPath));
	if (!reader)
		return 1;
	ZArchiveNodeHandle node = reader->LookUp(partName, false, true);
	if (node == ZARCHIVE_INVALID_NODE)
	{
		std::fprintf(stderr, "Partition not found: %s\n", partName.c_str());
		return 1;
	}
	if (!ExtractDir(reader.get(), node, partName, outDir))
	{
		std::fprintf(stderr, "Extraction failed for %s\n", partName.c_str());
		return 1;
	}
	std::printf("Extracted %s -> %s\n", partName.c_str(), outDir.c_str());
	return 0;
}

struct WriterFileCtx
{
	std::ofstream ofs;
	static void NewOut(const int32_t, void*) {}
	static void WriteOut(const void* data, size_t len, void* ctx)
	{
		static_cast<WriterFileCtx*>(ctx)->ofs.write(reinterpret_cast<const char*>(data), static_cast<std::streamsize>(len));
	}
};

static int CmdMakeBaseWua(const fs::path& wuaPath, const fs::path& outWuaPath)
{
	std::unique_ptr<ZArchiveReader> reader(ZArchiveReader::OpenFromFile(wuaPath));
	if (!reader)
		return 1;
	ZArchiveNodeHandle root = reader->LookUp("", false, true);
	if (root == ZARCHIVE_INVALID_NODE)
		return 1;
	std::string basePart;
	for (uint32_t i = 0; i < reader->GetDirEntryCount(root); ++i)
	{
		ZArchiveReader::DirEntry entry{};
		if (reader->GetDirEntry(root, i, entry) && entry.isDirectory)
		{
			std::string name(entry.name);
			if (name.rfind("00050000", 0) == 0)
			{
				basePart = name;
				break;
			}
		}
	}
	if (basePart.empty())
	{
		std::fprintf(stderr, "No 00050000 base partition in %s\n", wuaPath.c_str());
		return 1;
	}
	ZArchiveNodeHandle baseNode = reader->LookUp(basePart, false, true);
	WriterFileCtx ctx;
	fs::create_directories(outWuaPath.parent_path());
	ctx.ofs.open(outWuaPath, std::ios::binary | std::ios::trunc);
	if (!ctx.ofs)
		return 1;
	ZArchiveWriter writer(&WriterFileCtx::NewOut, &WriterFileCtx::WriteOut, &ctx);
	if (!CopyDirToWriter(reader.get(), &writer, baseNode, basePart, basePart))
		return 1;
	writer.Finalize();
	ctx.ofs.close();
	std::printf("Built base-only WUA (%s) -> %s\n", basePart.c_str(), outWuaPath.c_str());
	return 0;
}

int main(int argc, char** argv)
{
	if (argc < 3)
	{
		std::fprintf(stderr, "Usage:\n  %s list <file.wua>\n  %s extract <file.wua> <partition> <out_dir>\n  %s make-base <file.wua> <out_base.wua>\n", argv[0], argv[0], argv[0]);
		return 2;
	}
	const std::string cmd = argv[1];
	if (cmd == "list")
		return CmdList(argv[2]);
	if (cmd == "extract" && argc >= 5)
		return CmdExtract(argv[2], argv[3], argv[4]);
	if (cmd == "make-base" && argc >= 4)
		return CmdMakeBaseWua(argv[2], argv[3]);
	return 2;
}

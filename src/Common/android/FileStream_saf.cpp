#include "FileStream_saf.h"
#include "FilesystemAndroid.h"

#include <cerrno>
#include <sys/stat.h>
#include <unistd.h>

FileStreamSAF* FileStreamSAF::OpenFile(const fs::path& path)
{
	auto fileStream = new FileStreamSAF(path);
	if (fileStream->m_isValid)
	{
		return fileStream;
	}

	delete fileStream;
	return nullptr;
}

FileStreamSAF::~FileStreamSAF()
{
	if (m_fd >= 0)
	{
		close(m_fd);
		m_fd = -1;
	}
}

void FileStreamSAF::SetPosition(uint64 pos)
{
	if (!m_isValid)
		return;
	m_pos = pos;
}

uint64 FileStreamSAF::GetSize()
{
	cemu_assert(m_isValid);
	return m_size;
}

bool FileStreamSAF::SetEndOfFile()
{
	return true;
}

void FileStreamSAF::extract(std::vector<uint8>& data)
{
	if (!m_isValid)
		return;
	uint64 fileSize = GetSize();
	SetPosition(0);
	data.resize(fileSize);
	readData(data.data(), static_cast<uint32>(fileSize));
}

uint32 FileStreamSAF::readData(void* data, uint32 length)
{
	if (!m_isValid || m_fd < 0 || length == 0)
		return 0;
	uint8* dst = static_cast<uint8*>(data);
	uint32 totalRead = 0;
	while (totalRead < length)
	{
		const ssize_t n = pread64(m_fd, dst + totalRead, length - totalRead, static_cast<off64_t>(m_pos + totalRead));
		if (n > 0)
		{
			totalRead += static_cast<uint32>(n);
			continue;
		}
		if (n < 0 && errno == EINTR)
			continue;
		break;
	}
	m_pos += totalRead;
	return totalRead;
}

bool FileStreamSAF::readU64(uint64& v)
{
	return readData(&v, sizeof(uint64)) == sizeof(uint64);
}

bool FileStreamSAF::readU32(uint32& v)
{
	return readData(&v, sizeof(uint32)) == sizeof(uint32);
}

bool FileStreamSAF::readU8(uint8& v)
{
	return readData(&v, sizeof(uint8)) == sizeof(uint8);
}

bool FileStreamSAF::readLine(std::string& line)
{
	line.clear();
	uint8 c;
	bool isEOF = true;
	while (readU8(c))
	{
		isEOF = false;
		if (c == '\r')
			continue;
		if (c == '\n')
			break;
		line.push_back((char)c);
	}
	return !isEOF;
}

sint32 FileStreamSAF::writeData(const void* data, sint32 length)
{
	throw std::runtime_error("write operation not supported");
}

void FileStreamSAF::writeU64(uint64 v)
{
	throw std::runtime_error("write operation not supported");
}

void FileStreamSAF::writeU32(uint32 v)
{
	throw std::runtime_error("write operation not supported");
}

void FileStreamSAF::writeU8(uint8 v)
{
	throw std::runtime_error("write operation not supported");
}

void FileStreamSAF::writeStringFmt(const char* format, ...)
{
	throw std::runtime_error("write operation not supported");
}

void FileStreamSAF::writeString(const char* str)
{
	throw std::runtime_error("write operation not supported");
}

void FileStreamSAF::writeLine(const char* str)
{
	throw std::runtime_error("write operation not supported");
}

void FileStreamSAF::Flush()
{
	throw std::runtime_error("write operation not supported");
}

FileStreamSAF::FileStreamSAF(const fs::path& uri)
{
	m_fd = FilesystemAndroid::OpenContentUri(uri);
	if (m_fd < 0)
		return;
	struct stat64 st{};
	if (fstat64(m_fd, &st) == 0 && st.st_size >= 0)
	{
		m_size = static_cast<uint64>(st.st_size);
		m_isValid = true;
	}
	else
	{
		const off64_t endPos = lseek64(m_fd, 0, SEEK_END);
		if (endPos >= 0)
		{
			m_size = static_cast<uint64>(endPos);
			lseek64(m_fd, 0, SEEK_SET);
			m_isValid = true;
		}
		else
		{
			close(m_fd);
			m_fd = -1;
		}
	}
}
